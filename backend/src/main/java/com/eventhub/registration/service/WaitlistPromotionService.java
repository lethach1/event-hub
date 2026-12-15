package com.eventhub.registration.service;

import com.eventhub.event.entity.Event;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.event.RegistrationCreatedEvent;
import com.eventhub.registration.repo.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Facade đôn waitlist khi có chỗ trống (cancel / expire / scheduler).
 */
@Service
@RequiredArgsConstructor
public class WaitlistPromotionService {

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final RegistrationStateMachine stateMachine;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock appClock;

    /**
     * Caller phải đang trong transaction; event nên đã bị lock nếu cần.
     */
    @Transactional
    public void promoteNextIfPossible(Long eventId) {
        Event event = eventRepository.findByIdForUpdate(eventId).orElse(null);
        if (event == null) {
            return;
        }
        long seatsUsed = registrationRepository.countSeatsUsed(eventId);
        if (seatsUsed >= event.getCapacity()) {
            return;
        }

        List<Registration> waitlisted = registrationRepository.findWaitlistedFifo(eventId);
        if (waitlisted.isEmpty()) {
            return;
        }

        Registration next = waitlisted.get(0);
        next = registrationRepository.findByIdForUpdate(next.getId()).orElse(null);
        if (next == null || next.getStatus() != RegistrationStatus.WAITLISTED) {
            return;
        }

        Instant now = Instant.now(appClock);
        boolean paid = event.getTicketPrice() != null && event.getTicketPrice() > 0;
        if (paid) {
            stateMachine.assertTransition(RegistrationStatus.WAITLISTED, RegistrationStatus.PENDING_PAYMENT);
            next.setStatus(RegistrationStatus.PENDING_PAYMENT);
            next.setHoldExpiresAt(holdExpiresAt(now, event));
            next.markActive();
        } else {
            stateMachine.assertTransition(RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED);
            next.setStatus(RegistrationStatus.CONFIRMED);
            next.setHoldExpiresAt(null);
            next.markActive();
        }
        registrationRepository.save(next);

        eventPublisher.publishEvent(new RegistrationCreatedEvent(
                next.getId(),
                next.getUser().getEmail(),
                next.getCode(),
                event.getTitle(),
                next.getStatus()));
    }

    private Instant holdExpiresAt(Instant now, Event event) {
        Instant byHold = now.plus(event.getHoldHours(), ChronoUnit.HOURS);
        Instant start = event.getStartAt();
        return byHold.isBefore(start) ? byHold : start;
    }
}
