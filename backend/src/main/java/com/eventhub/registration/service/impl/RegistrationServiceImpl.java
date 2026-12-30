package com.eventhub.registration.service.impl;

import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.common.code.RegistrationCodeGenerator;
import com.eventhub.common.api.PageResponse;
import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.security.SecurityUtils;
import com.eventhub.common.util.PageUtils;
import com.eventhub.common.util.TimeUtils;
import com.eventhub.event.entity.Event;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.event.service.RegistrationWindow;
import com.eventhub.notification.NotificationService;
import com.eventhub.registration.dto.CancelRegistrationDTO;
import com.eventhub.registration.dto.MyRegistrationQueryDTO;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.registration.service.HoldPolicy;
import com.eventhub.registration.service.RegistrationService;
import com.eventhub.registration.service.RegistrationSnapshot;
import com.eventhub.registration.service.RegistrationStateMachine;
import com.eventhub.registration.service.RegistrationViewAssembler;
import com.eventhub.registration.service.SelfCancelPolicy;
import com.eventhub.registration.service.WaitlistPromotionService;
import com.eventhub.registration.vo.RegistrationDetailVO;
import com.eventhub.registration.vo.RegistrationListVO;
import com.eventhub.user.entity.User;
import com.eventhub.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RegistrationServiceImpl implements RegistrationService {

    private static final byte ACTIVE = 1;

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final RegistrationCodeGenerator codeGenerator;
    private final RegistrationStateMachine stateMachine;
    private final WaitlistPromotionService waitlistPromotionService;
    private final RegistrationViewAssembler assembler;
    private final SelfCancelPolicy selfCancelPolicy;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final Clock appClock;

    /** UC-08. Khóa sự kiện trước tiên; thứ tự kiểm tra: BR-01 → BR-02 → BR-16 → BR-03. */
    @Override
    @Transactional
    public RegistrationDetailVO register(Long eventId) {
        Event event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new NotFoundException(MsgCode.EVENT_NOT_FOUND));
        User user = currentUser();
        Instant now = Instant.now(appClock);
        if (!RegistrationWindow.isOpen(event, now)) {
            throw new BusinessException(MsgCode.MSG_09);
        }
        if (registrationRepository.existsByUserIdAndEventIdAndActiveSlot(user.getId(), eventId, ACTIVE)) {
            throw new BusinessException(MsgCode.MSG_08);
        }
        boolean paid = event.getTicketPrice() > 0;
        if (!paid && user.getBlockedUntil() != null
                && !user.getBlockedUntil().isBefore(TimeUtils.today(appClock))) {
            throw new BusinessException(MsgCode.MSG_11, TimeUtils.date(user.getBlockedUntil()));
        }

        RegistrationStatus status;
        if (registrationRepository.countSeatsUsed(eventId) < event.getCapacity()) {
            status = paid ? RegistrationStatus.PENDING_PAYMENT : RegistrationStatus.CONFIRMED;
        } else if (Boolean.TRUE.equals(event.getWaitlistEnabled())) {
            status = RegistrationStatus.WAITLISTED;
        } else {
            throw new BusinessException(MsgCode.MSG_10);
        }

        Registration registration = new Registration();
        registration.setCode(codeGenerator.nextCode());
        registration.setQrToken(codeGenerator.nextQrToken());
        registration.setUser(user);
        registration.setEvent(event);
        registration.setStatus(status);
        registration.setAmountDue(event.getTicketPrice());
        registration.setHoldExpiresAt(status == RegistrationStatus.PENDING_PAYMENT
                ? HoldPolicy.expiresAt(now, event) : null);
        registration.setRegisteredAt(now);
        registration.markActive();
        Registration saved = registrationRepository.saveAndFlush(registration);
        auditService.record(AuditAction.CREATE_REGISTRATION, "REGISTRATION", saved.getId(),
                null, RegistrationSnapshot.of(saved));
        notificationService.registrationCreated(saved,
                status == RegistrationStatus.WAITLISTED ? assembler.position(saved) : 0);
        return assembler.toDetail(saved);
    }

    @Override
    public PageResponse<RegistrationListVO> myRegistrations(MyRegistrationQueryDTO query) {
        PageRequest pageable = PageUtils.of(query.getPage(), query.getSize(), 20,
                Sort.by(Sort.Direction.DESC, "registeredAt", "id"));
        Page<Registration> page = registrationRepository.findByUserAndStatuses(
                SecurityUtils.requireCurrentUserId(), statusesOf(query), pageable);
        return PageResponse.of(assembler.toList(page.getContent()),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Override
    public RegistrationDetailVO myRegistrationDetail(String code) {
        Registration registration = registrationRepository.findByCode(code)
                .orElseThrow(() -> new NotFoundException(MsgCode.REGISTRATION_NOT_FOUND));
        assertOwner(registration);
        return assembler.toDetail(registration);
    }

    /** UC-10. */
    @Override
    @Transactional
    public RegistrationDetailVO cancel(String code, CancelRegistrationDTO dto) {
        Event event = lockEventOf(code);
        Registration registration = lockOwned(code);
        RegistrationStatus from = registration.getStatus();
        if (!selfCancelPolicy.isCancellableStatus(from)) {
            throw new BusinessException(MsgCode.REGISTRATION_INVALID_STATE);
        }
        if (!selfCancelPolicy.withinPolicy(registration, Instant.now(appClock))) {
            throw new BusinessException(MsgCode.MSG_12);
        }
        boolean refund = from == RegistrationStatus.CONFIRMED && registration.getAmountDue() > 0;
        String reason = dto == null || dto.getReason() == null || dto.getReason().isBlank()
                ? "Người tham gia tự hủy" : dto.getReason().trim();
        close(registration, refund ? RegistrationStatus.REFUND_PENDING : RegistrationStatus.CANCELLED, reason);
        if (from.holdsSeat()) {
            // Kể cả RefundPending cũng nhả chỗ ngay (UC-10), nên đôn danh sách chờ luôn.
            waitlistPromotionService.fillFreeSeats(event);
        }
        return assembler.toDetail(registration);
    }

    @Override
    @Transactional
    public RegistrationDetailVO leaveWaitlist(String code) {
        lockEventOf(code);
        Registration registration = lockOwned(code);
        if (registration.getStatus() != RegistrationStatus.WAITLISTED) {
            throw new BusinessException(MsgCode.REGISTRATION_INVALID_STATE);
        }
        close(registration, RegistrationStatus.CANCELLED, "Rời danh sách chờ");
        return assembler.toDetail(registration);
    }

    private void close(Registration registration, RegistrationStatus to, String reason) {
        RegistrationSnapshot before = RegistrationSnapshot.of(registration);
        stateMachine.assertTransition(registration.getStatus(), to);
        registration.setStatus(to);
        if (to == RegistrationStatus.REFUND_PENDING) {
            registration.markActive();
        } else {
            registration.clearActiveSlot();
        }
        registration.setHoldExpiresAt(null);
        registration.setCancelReason(reason);
        registration.setCancelledBy(registration.getUser().getId());
        registrationRepository.saveAndFlush(registration);
        auditService.record(AuditAction.CANCEL_REGISTRATION, "REGISTRATION", registration.getId(),
                before, RegistrationSnapshot.of(registration));
    }

    private Event lockEventOf(String code) {
        return registrationRepository.findEventIdByCode(code)
                .flatMap(eventRepository::findByIdForUpdate)
                .orElseThrow(() -> new NotFoundException(MsgCode.REGISTRATION_NOT_FOUND));
    }

    private Registration lockOwned(String code) {
        Registration registration = registrationRepository.findByCodeForUpdate(code)
                .orElseThrow(() -> new NotFoundException(MsgCode.REGISTRATION_NOT_FOUND));
        assertOwner(registration);
        return registration;
    }

    /** Vé của người khác trả 404, không để lộ là vé có tồn tại (SRS mục 10). */
    private void assertOwner(Registration registration) {
        if (!registration.getUser().getId().equals(SecurityUtils.requireCurrentUserId())) {
            throw new NotFoundException(MsgCode.REGISTRATION_NOT_FOUND);
        }
    }

    private User currentUser() {
        return userRepository.findById(SecurityUtils.requireCurrentUserId())
                .orElseThrow(() -> new NotFoundException(MsgCode.USER_NOT_FOUND));
    }

    private static Set<RegistrationStatus> statusesOf(MyRegistrationQueryDTO query) {
        if (query.getStatus() != null) {
            return EnumSet.of(query.getStatus());
        }
        if (query.getGroup() == MyRegistrationQueryDTO.Group.ACTIVE) {
            return RegistrationStatus.ACTIVE;
        }
        if (query.getGroup() == MyRegistrationQueryDTO.Group.HISTORY) {
            return EnumSet.complementOf(EnumSet.copyOf(RegistrationStatus.ACTIVE));
        }
        return EnumSet.allOf(RegistrationStatus.class);
    }
}
