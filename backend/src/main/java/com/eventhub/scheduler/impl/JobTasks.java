package com.eventhub.scheduler.impl;

import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.event.service.EventStateMachine;
import com.eventhub.notification.EmailMessage;
import com.eventhub.notification.NotificationService;
import com.eventhub.notification.entity.EmailSendStatus;
import com.eventhub.notification.repo.EmailLogRepository;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.registration.service.RegistrationSnapshot;
import com.eventhub.registration.service.RegistrationStateMachine;
import com.eventhub.registration.service.WaitlistPromotionService;
import com.eventhub.scheduler.NoShowHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Từng việc nhỏ của tác vụ định kỳ, mỗi lượt/sự kiện một transaction riêng: một bản ghi lỗi không làm
 * mất kết quả của các bản ghi khác. Mọi hàm đều kiểm tra lại điều kiện sau khi khóa nên chạy lại an toàn.
 */
@Component
@RequiredArgsConstructor
public class JobTasks {

    static final String REMINDER = "EM-07";
    private static final int MAX_REMINDER_HOURS = 168;

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final RegistrationStateMachine registrationStateMachine;
    private final EventStateMachine eventStateMachine;
    private final WaitlistPromotionService waitlistPromotionService;
    private final NotificationService notificationService;
    private final EmailLogRepository emailLogRepository;
    private final AuditService auditService;
    private final NoShowHandler noShowHandler;

    /**
     * BR-06: hết hạn giữ chỗ và đôn người kế tiếp trong cùng transaction, để chỗ vừa nhả
     * không bị người đăng ký mới chen trước danh sách chờ.
     *
     * @return số người được đôn, hoặc -1 nếu lượt không còn cần xử lý
     */
    @Transactional
    public int expireHold(Long registrationId, Instant now) {
        Event event = registrationRepository.findEventIdById(registrationId)
                .flatMap(eventRepository::findByIdForUpdate).orElseThrow();
        Registration reg = registrationRepository.findByIdForUpdate(registrationId).orElseThrow();
        if (reg.getStatus() != RegistrationStatus.PENDING_PAYMENT
                || reg.getHoldExpiresAt() == null || reg.getHoldExpiresAt().isAfter(now)) {
            return -1;
        }
        RegistrationSnapshot before = RegistrationSnapshot.of(reg);
        registrationStateMachine.assertTransition(reg.getStatus(), RegistrationStatus.EXPIRED);
        reg.setStatus(RegistrationStatus.EXPIRED);
        reg.clearActiveSlot();
        registrationRepository.saveAndFlush(reg);
        auditService.record(AuditAction.EXPIRE_REGISTRATION, "REGISTRATION", reg.getId(),
                before, RegistrationSnapshot.of(reg));
        notificationService.holdExpired(reg);
        return waitlistPromotionService.fillFreeSeats(event);
    }

    @Transactional
    public int promoteWaitlist(Long eventId) {
        return eventRepository.findByIdForUpdate(eventId).map(waitlistPromotionService::fillFreeSeats).orElse(0);
    }

    @Transactional
    public boolean transitionEvent(Long eventId, EventStatus from, EventStatus to, Instant now) {
        Event event = eventRepository.findByIdForUpdate(eventId).orElseThrow();
        Instant dueAt = to == EventStatus.ONGOING ? event.getStartAt() : event.getEndAt();
        if (event.getStatus() != from || dueAt.isAfter(now)) {
            return false;
        }
        eventStateMachine.assertTransition(from, to);
        event.setStatus(to);
        event.setUnlisted(from == EventStatus.HIDDEN);
        eventRepository.save(event);
        auditService.record(to == EventStatus.ONGOING ? AuditAction.START_EVENT : AuditAction.COMPLETE_EVENT,
                "EVENT", eventId, Map.of("status", from), Map.of("status", to));
        return true;
    }

    @Transactional
    public boolean markNoShow(Long registrationId) {
        Registration reg = registrationRepository.findByIdForUpdate(registrationId).orElseThrow();
        if (reg.getStatus() != RegistrationStatus.CONFIRMED) {
            return false;
        }
        RegistrationSnapshot before = RegistrationSnapshot.of(reg);
        registrationStateMachine.assertTransition(reg.getStatus(), RegistrationStatus.NO_SHOW);
        reg.setStatus(RegistrationStatus.NO_SHOW);
        reg.clearActiveSlot();
        registrationRepository.save(reg);
        auditService.record(AuditAction.MARK_NO_SHOW, "REGISTRATION", reg.getId(),
                before, RegistrationSnapshot.of(reg));
        noShowHandler.onNoShow(reg);
        return true;
    }

    /**
     * Các email nhắc lịch đã đến mốc và chưa gửi thành công (NFR-09). Lần gửi lỗi trước đó sẽ được gửi lại.
     * Người đăng ký sát giờ đã qua cả hai mốc chỉ nhận một email, theo mốc gần nhất.
     */
    @Transactional(readOnly = true)
    public List<EmailMessage> dueReminders(Instant now) {
        List<EmailMessage> due = new ArrayList<>();
        for (Registration reg : registrationRepository.findReminderCandidates(
                now, now.plus(MAX_REMINDER_HOURS, ChronoUnit.HOURS))) {
            Event event = reg.getEvent();
            Stream.of(event.getReminderHours1(), event.getReminderHours2())
                    .filter(Objects::nonNull)
                    .map(hours -> event.getStartAt().minus(hours, ChronoUnit.HOURS))
                    .filter(at -> !at.isAfter(now))
                    .max(Comparator.naturalOrder())
                    .map(JobTasks::reminderMark)
                    .filter(mark -> !emailLogRepository.existsByEmailTypeAndRegistrationIdAndReminderMarkAndSendStatusNot(
                            REMINDER, reg.getId(), mark, EmailSendStatus.FAILED))
                    .ifPresent(mark -> due.add(notificationService.reminder(reg, mark)));
        }
        return due;
    }

    /** Mốc gắn với thời điểm nhắc, nên sự kiện dời lịch thì được nhắc lại theo lịch mới. */
    private static String reminderMark(Instant remindAt) {
        return "R@" + remindAt.getEpochSecond() / 60;
    }
}
