package com.eventhub.checkin.service.impl;

import com.eventhub.checkin.dto.ScanRequestDTO;
import com.eventhub.checkin.rule.CheckInContext;
import com.eventhub.checkin.rule.CheckInRuleEngine;
import com.eventhub.checkin.service.CheckInService;
import com.eventhub.checkin.vo.CheckInEventVO;
import com.eventhub.checkin.vo.CheckInStatsVO;
import com.eventhub.checkin.vo.ScanResultVO;
import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.security.SecurityUtils;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.registration.service.RegistrationSnapshot;
import com.eventhub.registration.service.RegistrationStateMachine;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CheckInServiceImpl implements CheckInService {

    /** Gồm cả HIDDEN: ẩn sự kiện không làm vé đã cấp mất giá trị (UC-18). */
    private static final Set<EventStatus> CHECKIN_STATUSES =
            EnumSet.of(EventStatus.PUBLISHED, EventStatus.HIDDEN, EventStatus.ONGOING);

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final CheckInRuleEngine ruleEngine;
    private final RegistrationStateMachine stateMachine;
    private final AuditService auditService;
    private final Clock appClock;

    @Override
    public List<CheckInEventVO> listCheckInEvents() {
        return eventRepository.findNotEnded(CHECKIN_STATUSES, Instant.now(appClock)).stream()
                .map(CheckInServiceImpl::toEventVO)
                .toList();
    }

    /** UC-16: khóa sự kiện (chia sẻ) và lượt đăng ký rồi mới kiểm tra, nên hai người quét cùng lúc chỉ một lần thành công. */
    @Override
    @Transactional
    public ScanResultVO scan(Long eventId, ScanRequestDTO dto) {
        Event event = usable(eventRepository.findByIdForShare(eventId));
        Registration registration = findTicket(dto).orElse(null);
        Instant now = Instant.now(appClock);
        ruleEngine.evaluate(CheckInContext.builder().event(event).registration(registration).now(now).build());

        RegistrationSnapshot before = RegistrationSnapshot.of(registration);
        stateMachine.assertTransition(registration.getStatus(), RegistrationStatus.CHECKED_IN);
        registration.setStatus(RegistrationStatus.CHECKED_IN);
        registration.setCheckedInAt(now);
        registration.setCheckedInBy(SecurityUtils.requireCurrentUserId());
        Registration saved = registrationRepository.save(registration);
        auditService.record(AuditAction.CHECK_IN, "REGISTRATION", saved.getId(),
                before, RegistrationSnapshot.of(saved));
        return ScanResultVO.builder()
                .code(saved.getCode())
                .messageCode(MsgCode.MSG_37.getCode())
                .message(MsgCode.MSG_37.getMessage())
                .attendeeName(saved.getUser().getFullName())
                .status(saved.getStatus())
                .checkedInAt(saved.getCheckedInAt())
                .build();
    }

    @Override
    public CheckInStatsVO stats(Long eventId) {
        usable(eventRepository.findById(eventId));
        long checkedIn = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.CHECKED_IN);
        long confirmed = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.CONFIRMED);
        return CheckInStatsVO.builder()
                .eventId(eventId)
                .checkedIn(checkedIn)
                .confirmed(confirmed)
                .totalExpected(checkedIn + confirmed)
                .build();
    }

    /** Giá trị nhập vào có thể là nội dung QR hoặc mã vé gõ tay, nên thử lần lượt cả hai. */
    private Optional<Registration> findTicket(ScanRequestDTO dto) {
        Optional<Registration> byQr = StringUtils.hasText(dto.getQrToken())
                ? registrationRepository.findByQrTokenForUpdate(dto.getQrToken().trim()) : Optional.empty();
        return byQr.isPresent() || !StringUtils.hasText(dto.getCode()) ? byQr
                : registrationRepository.findByCodeForUpdate(dto.getCode().trim());
    }

    private static Event usable(Optional<Event> event) {
        return event
                .filter(e -> e.getStatus() != EventStatus.DRAFT && e.getStartAt() != null)
                .orElseThrow(() -> new NotFoundException(MsgCode.EVENT_NOT_FOUND));
    }

    private static CheckInEventVO toEventVO(Event event) {
        return CheckInEventVO.builder()
                .id(event.getId())
                .title(event.getTitle())
                .startAt(event.getStartAt())
                .endAt(event.getEndAt())
                .status(event.getStatus())
                .checkinOpenMinutes(event.getCheckinOpenMinutes())
                .build();
    }
}
