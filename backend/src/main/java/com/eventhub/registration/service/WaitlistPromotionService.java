package com.eventhub.registration.service;

import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.notification.NotificationService;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.repo.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/** BR-08: đôn danh sách chờ ngay khi có chỗ trống (hủy vé, hết hạn giữ chỗ, tăng sức chứa, job định kỳ). */
@Service
@RequiredArgsConstructor
public class WaitlistPromotionService {

    private final RegistrationRepository registrationRepository;
    private final RegistrationStateMachine stateMachine;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final Clock appClock;

    /**
     * Lấp đầy mọi chỗ trống hiện có.
     *
     * @param event sự kiện đã được khóa ({@code findByIdForUpdate}) trong transaction hiện tại
     * @return số người được đôn
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int fillFreeSeats(Event event) {
        Instant now = Instant.now(appClock);
        boolean stillOpen = event.getStatus() == EventStatus.PUBLISHED || event.getStatus() == EventStatus.HIDDEN;
        if (!stillOpen || !now.isBefore(event.getStartAt())) {
            return 0;
        }
        registrationRepository.flush();
        long free = event.getCapacity() - registrationRepository.countSeatsUsed(event.getId());
        if (free <= 0) {
            return 0;
        }
        List<Registration> next = registrationRepository.findWaitlistedFifoForUpdate(
                event.getId(), PageRequest.of(0, (int) Math.min(free, Integer.MAX_VALUE)));
        next.forEach(reg -> promote(reg, event, now));
        return next.size();
    }

    private void promote(Registration reg, Event event, Instant now) {
        RegistrationSnapshot before = RegistrationSnapshot.of(reg);
        boolean paid = reg.getAmountDue() > 0;
        RegistrationStatus to = paid ? RegistrationStatus.PENDING_PAYMENT : RegistrationStatus.CONFIRMED;
        stateMachine.assertTransition(reg.getStatus(), to);
        reg.setStatus(to);
        reg.setHoldExpiresAt(paid ? HoldPolicy.expiresAt(now, event) : null);
        registrationRepository.save(reg);
        auditService.record(AuditAction.PROMOTE_REGISTRATION, "REGISTRATION", reg.getId(),
                before, RegistrationSnapshot.of(reg));
        notificationService.promotedFromWaitlist(reg);
    }
}
