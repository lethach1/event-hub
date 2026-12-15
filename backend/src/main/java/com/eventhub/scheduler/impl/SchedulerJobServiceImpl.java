package com.eventhub.scheduler.impl;

import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.event.service.EventStateMachine;
import com.eventhub.notification.EmailService;
import com.eventhub.notification.entity.EmailLog;
import com.eventhub.notification.entity.EmailSendStatus;
import com.eventhub.notification.repo.EmailLogRepository;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.registration.service.RegistrationStateMachine;
import com.eventhub.registration.service.WaitlistPromotionService;
import com.eventhub.scheduler.NoShowHandler;
import com.eventhub.scheduler.SchedulerJobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SchedulerJobServiceImpl implements SchedulerJobService {

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final RegistrationStateMachine registrationStateMachine;
    private final EventStateMachine eventStateMachine;
    private final WaitlistPromotionService waitlistPromotionService;
    private final EmailLogRepository emailLogRepository;
    private final EmailService emailService;
    private final ObjectProvider<NoShowHandler> noShowHandler;
    private final Clock appClock;

    @Override
    @Transactional
    public Map<String, Integer> runAll() {
        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("expiredHolds", expireHolds());
        result.put("promotedWaitlist", promoteWaitlists());
        result.put("eventsStarted", startEvents());
        result.put("eventsCompleted", completeEvents());
        result.put("noShows", markNoShows());
        result.put("reminders", sendReminders());
        log.info("Scheduler run: {}", result);
        return result;
    }

    private int expireHolds() {
        Instant now = Instant.now(appClock);
        List<Registration> expired = registrationRepository.findExpiredHolds(now);
        int count = 0;
        for (Registration reg : expired) {
            Registration locked = registrationRepository.findByIdForUpdate(reg.getId()).orElse(null);
            if (locked == null || locked.getStatus() != RegistrationStatus.PENDING_PAYMENT) {
                continue;
            }
            if (locked.getHoldExpiresAt() == null || !locked.getHoldExpiresAt().isBefore(now)) {
                continue;
            }
            registrationStateMachine.assertTransition(RegistrationStatus.PENDING_PAYMENT, RegistrationStatus.EXPIRED);
            locked.setStatus(RegistrationStatus.EXPIRED);
            locked.clearActiveSlot();
            locked.setHoldExpiresAt(null);
            registrationRepository.save(locked);
            waitlistPromotionService.promoteNextIfPossible(locked.getEvent().getId());
            count++;
        }
        return count;
    }

    private int promoteWaitlists() {
        int count = 0;
        for (Long eventId : registrationRepository.findEventIdsWithWaitlist()) {
            long before = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.WAITLISTED);
            waitlistPromotionService.promoteNextIfPossible(eventId);
            long after = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.WAITLISTED);
            if (after < before) {
                count += (int) (before - after);
            }
        }
        return count;
    }

    private int startEvents() {
        Instant now = Instant.now(appClock);
        int count = 0;
        for (Event event : eventRepository.findByStatusAndStartAtLessThanEqual(EventStatus.PUBLISHED, now)) {
            Event locked = eventRepository.findByIdForUpdate(event.getId()).orElse(null);
            if (locked == null || locked.getStatus() != EventStatus.PUBLISHED) {
                continue;
            }
            eventStateMachine.assertTransition(EventStatus.PUBLISHED, EventStatus.ONGOING);
            locked.setStatus(EventStatus.ONGOING);
            eventRepository.save(locked);
            count++;
        }
        return count;
    }

    private int completeEvents() {
        Instant now = Instant.now(appClock);
        int count = 0;
        for (Event event : eventRepository.findByStatusAndEndAtLessThanEqual(EventStatus.ONGOING, now)) {
            Event locked = eventRepository.findByIdForUpdate(event.getId()).orElse(null);
            if (locked == null || locked.getStatus() != EventStatus.ONGOING) {
                continue;
            }
            eventStateMachine.assertTransition(EventStatus.ONGOING, EventStatus.COMPLETED);
            locked.setStatus(EventStatus.COMPLETED);
            eventRepository.save(locked);
            count++;
        }
        return count;
    }

    private int markNoShows() {
        int count = 0;
        for (Event event : eventRepository.findByStatus(EventStatus.COMPLETED)) {
            for (Registration reg : registrationRepository.findConfirmedByEventId(event.getId())) {
                Registration locked = registrationRepository.findByIdForUpdate(reg.getId()).orElse(null);
                if (locked == null || locked.getStatus() != RegistrationStatus.CONFIRMED) {
                    continue;
                }
                registrationStateMachine.assertTransition(RegistrationStatus.CONFIRMED, RegistrationStatus.NO_SHOW);
                locked.setStatus(RegistrationStatus.NO_SHOW);
                locked.clearActiveSlot();
                registrationRepository.save(locked);
                NoShowHandler handler = noShowHandler.getIfAvailable();
                if (handler != null) {
                    handler.onNoShow(locked);
                }
                count++;
            }
        }
        return count;
    }

    private int sendReminders() {
        Instant now = Instant.now(appClock);
        int count = 0;
        for (Registration reg : registrationRepository.findConfirmedForReminder()) {
            Event event = reg.getEvent();
            count += maybeRemind(reg, event, "R1", event.getReminderHours1(), now);
            if (event.getReminderHours2() != null) {
                count += maybeRemind(reg, event, "R2", event.getReminderHours2(), now);
            }
        }
        return count;
    }

    private int maybeRemind(Registration reg, Event event, String mark, Integer hoursBefore, Instant now) {
        if (hoursBefore == null || hoursBefore <= 0) {
            return 0;
        }
        Instant trigger = event.getStartAt().minus(hoursBefore, ChronoUnit.HOURS);
        if (now.isBefore(trigger)) {
            return 0;
        }
        // only send within 5 minutes after trigger to avoid late spam on first run after downtime... 
        // plan: idempotent via email_log; allow anytime after trigger until start
        if (!now.isBefore(event.getStartAt())) {
            return 0;
        }
        String emailType = "EM-05";
        if (emailLogRepository.existsByEmailTypeAndRegistrationIdAndReminderMark(emailType, reg.getId(), mark)) {
            return 0;
        }
        try {
            emailService.sendEventReminder(reg.getUser().getEmail(), reg.getCode(), event.getTitle(), mark);
            saveEmailLog(emailType, reg, mark, EmailSendStatus.SENT, null);
            return 1;
        } catch (Exception ex) {
            saveEmailLog(emailType, reg, mark, EmailSendStatus.FAILED, ex.getMessage());
            return 0;
        }
    }

    private void saveEmailLog(String type, Registration reg, String mark, EmailSendStatus status, String error) {
        EmailLog logEntry = new EmailLog();
        logEntry.setEmailType(type);
        logEntry.setRecipient(reg.getUser().getEmail());
        logEntry.setRegistrationId(reg.getId());
        logEntry.setEventId(reg.getEvent().getId());
        logEntry.setReminderMark(mark);
        logEntry.setSendStatus(status);
        logEntry.setErrorMessage(error == null ? null : error.substring(0, Math.min(500, error.length())));
        emailLogRepository.save(logEntry);
    }
}
