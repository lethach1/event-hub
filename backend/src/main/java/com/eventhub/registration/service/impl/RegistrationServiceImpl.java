package com.eventhub.registration.service.impl;

import com.eventhub.common.api.PageResponse;
import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.common.code.RegistrationCodeGenerator;
import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.security.EventHubPrincipal;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.registration.dto.CancelRegistrationDTO;
import com.eventhub.registration.dto.MyRegistrationQueryDTO;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.event.RegistrationCreatedEvent;
import com.eventhub.registration.mapper.RegistrationMapper;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.registration.service.RegistrationService;
import com.eventhub.registration.service.RegistrationStateMachine;
import com.eventhub.registration.service.WaitlistPromotionService;
import com.eventhub.registration.vo.RegistrationDetailVO;
import com.eventhub.registration.vo.RegistrationListVO;
import com.eventhub.user.entity.User;
import com.eventhub.user.entity.UserRole;
import com.eventhub.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RegistrationServiceImpl implements RegistrationService {

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final RegistrationCodeGenerator codeGenerator;
    private final RegistrationStateMachine stateMachine;
    private final WaitlistPromotionService waitlistPromotionService;
    private final RegistrationMapper registrationMapper;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock appClock;

    @Override
    @Transactional
    public RegistrationDetailVO register(Long eventId) {
        User user = requireAttendee();
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new BusinessException(MsgCode.MSG_04);
        }

        Event event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_07));

        Instant now = Instant.now(appClock);
        assertCanRegister(event, user, now);

        if (registrationRepository.existsByUserIdAndEventIdAndActiveSlot(user.getId(), eventId, (byte) 1)) {
            throw new BusinessException(MsgCode.MSG_08);
        }

        long seatsUsed = registrationRepository.countSeatsUsed(eventId);
        boolean paid = event.getTicketPrice() != null && event.getTicketPrice() > 0;
        RegistrationStatus status;
        Instant holdExpires = null;

        if (seatsUsed < event.getCapacity()) {
            status = paid ? RegistrationStatus.PENDING_PAYMENT : RegistrationStatus.CONFIRMED;
            if (paid) {
                holdExpires = holdExpiresAt(now, event);
            }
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
        registration.setAmountDue(event.getTicketPrice() == null ? 0L : event.getTicketPrice());
        registration.setHoldExpiresAt(holdExpires);
        registration.setRegisteredAt(now);
        registration.markActive();
        registration.setCreatedBy(user.getId());
        registration.setUpdatedBy(user.getId());

        Registration saved = registrationRepository.save(registration);
        eventPublisher.publishEvent(new RegistrationCreatedEvent(
                saved.getId(),
                user.getEmail(),
                saved.getCode(),
                event.getTitle(),
                saved.getStatus()));
        return registrationMapper.toDetailVO(saved);
    }

    @Override
    public PageResponse<RegistrationListVO> myRegistrations(MyRegistrationQueryDTO query) {
        User user = requireAttendee();
        int size = query.getSize() > 0 ? Math.min(query.getSize(), 100) : 20;
        int page = Math.max(query.getPage(), 0);
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "registeredAt"));

        Page<Registration> result;
        if (query.getStatus() != null) {
            result = registrationRepository.findByUserIdAndStatusIn(
                    user.getId(), EnumSet.of(query.getStatus()), pageable);
        } else {
            result = registrationRepository.findByUserId(user.getId(), pageable);
        }
        List<RegistrationListVO> items = result.getContent().stream()
                .map(registrationMapper::toListVO)
                .toList();
        return PageResponse.of(items, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Override
    public RegistrationDetailVO myRegistrationDetail(String code) {
        User user = requireAttendee();
        Registration registration = registrationRepository.findByCode(code)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_15));
        assertOwner(registration, user);
        return registrationMapper.toDetailVO(registration);
    }

    @Override
    @Transactional
    public RegistrationDetailVO cancel(String code, CancelRegistrationDTO dto) {
        User user = requireAttendee();
        Registration registration = registrationRepository.findByCodeForUpdate(code)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_15));
        assertOwner(registration, user);

        Event event = eventRepository.findByIdForUpdate(registration.getEvent().getId())
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_07));

        Instant now = Instant.now(appClock);
        assertSelfCancelAllowed(registration, event, now);

        RegistrationDetailVO before = registrationMapper.toDetailVO(registration);
        RegistrationStatus from = registration.getStatus();
        boolean freedSeat = from.holdsSeat();

        RegistrationStatus to;
        if (from == RegistrationStatus.CONFIRMED && registration.getAmountDue() != null && registration.getAmountDue() > 0) {
            to = RegistrationStatus.REFUND_PENDING;
            stateMachine.assertTransition(from, to);
            registration.setStatus(to);
            registration.markActive();
        } else {
            to = RegistrationStatus.CANCELLED;
            stateMachine.assertTransition(from, to);
            registration.setStatus(to);
            registration.clearActiveSlot();
        }

        registration.setCancelReason(dto != null && dto.getReason() != null ? dto.getReason().trim() : "Self cancel");
        registration.setCancelledBy(user.getId());
        if (to != RegistrationStatus.REFUND_PENDING) {
            registration.setHoldExpiresAt(null);
        }

        Registration saved = registrationRepository.save(registration);
        auditService.record(AuditAction.CANCEL_REGISTRATION, "REGISTRATION", saved.getId(), before,
                registrationMapper.toDetailVO(saved));

        if (freedSeat && to == RegistrationStatus.CANCELLED) {
            waitlistPromotionService.promoteNextIfPossible(event.getId());
        }

        return registrationMapper.toDetailVO(saved);
    }

    @Override
    @Transactional
    public RegistrationDetailVO leaveWaitlist(String code) {
        User user = requireAttendee();
        Registration registration = registrationRepository.findByCodeForUpdate(code)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_15));
        assertOwner(registration, user);
        if (registration.getStatus() != RegistrationStatus.WAITLISTED) {
            throw new BusinessException(MsgCode.MSG_12);
        }

        stateMachine.assertTransition(RegistrationStatus.WAITLISTED, RegistrationStatus.CANCELLED);
        registration.setStatus(RegistrationStatus.CANCELLED);
        registration.clearActiveSlot();
        registration.setCancelReason("Leave waitlist");
        registration.setCancelledBy(user.getId());
        return registrationMapper.toDetailVO(registrationRepository.save(registration));
    }

    private void assertCanRegister(Event event, User user, Instant now) {
        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new BusinessException(MsgCode.MSG_09);
        }
        Instant open = event.getRegisterOpenAt() != null ? event.getRegisterOpenAt() : Instant.EPOCH;
        Instant close = event.getRegisterCloseAt() != null ? event.getRegisterCloseAt() : event.getStartAt();
        if (now.isBefore(open) || !now.isBefore(close)) {
            throw new BusinessException(MsgCode.MSG_09);
        }

        boolean free = event.getTicketPrice() == null || event.getTicketPrice() == 0;
        if (free && user.getBlockedUntil() != null) {
            LocalDate today = LocalDate.now(appClock.withZone(java.time.ZoneId.of("Asia/Ho_Chi_Minh")));
            if (!user.getBlockedUntil().isBefore(today)) {
                throw new BusinessException(MsgCode.MSG_11);
            }
        }
    }

    private void assertSelfCancelAllowed(Registration registration, Event event, Instant now) {
        RegistrationStatus status = registration.getStatus();
        if (status != RegistrationStatus.WAITLISTED
                && status != RegistrationStatus.PENDING_PAYMENT
                && status != RegistrationStatus.CONFIRMED) {
            throw new BusinessException(MsgCode.MSG_12);
        }
        if (status == RegistrationStatus.WAITLISTED) {
            return;
        }
        if (!Boolean.TRUE.equals(event.getSelfCancelEnabled())) {
            throw new BusinessException(MsgCode.MSG_14);
        }
        int hours = event.getSelfCancelBeforeHours() == null ? 0 : event.getSelfCancelBeforeHours();
        Instant deadline = event.getStartAt().minus(hours, ChronoUnit.HOURS);
        if (!now.isBefore(deadline)) {
            throw new BusinessException(MsgCode.MSG_13);
        }
    }

    private Instant holdExpiresAt(Instant now, Event event) {
        Instant byHold = now.plus(event.getHoldHours(), ChronoUnit.HOURS);
        return byHold.isBefore(event.getStartAt()) ? byHold : event.getStartAt();
    }

    private User requireAttendee() {
        EventHubPrincipal principal = currentPrincipal();
        if (principal.getRole() != UserRole.ATTENDEE) {
            throw new BusinessException(MsgCode.MSG_01);
        }
        return userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_40));
    }

    private EventHubPrincipal currentPrincipal() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof EventHubPrincipal principal)) {
            throw new BusinessException(MsgCode.MSG_01);
        }
        return principal;
    }

    private void assertOwner(Registration registration, User user) {
        if (!registration.getUser().getId().equals(user.getId())) {
            throw new NotFoundException(MsgCode.MSG_15);
        }
    }
}
