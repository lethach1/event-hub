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
import com.eventhub.registration.service.RegistrationStateMachine;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CheckInServiceImpl implements CheckInService {

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final CheckInRuleEngine ruleEngine;
    private final RegistrationStateMachine stateMachine;
    private final AuditService auditService;
    private final Clock appClock;

    @Override
    public List<CheckInEventVO> listCheckInEvents() {
        Instant now = Instant.now(appClock);
        return eventRepository.findAll().stream()
                .filter(e -> e.getStatus() == EventStatus.PUBLISHED || e.getStatus() == EventStatus.ONGOING)
                .filter(e -> !e.getEndAt().isBefore(now.minusSeconds(3600)))
                .sorted((a, b) -> a.getStartAt().compareTo(b.getStartAt()))
                .map(this::toEventVO)
                .toList();
    }

    @Override
    @Transactional
    public ScanResultVO scan(Long eventId, ScanRequestDTO dto) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_07));

        Registration registration = null;
        if (StringUtils.hasText(dto.getQrToken())) {
            registration = registrationRepository.findByQrTokenForUpdate(dto.getQrToken().trim()).orElse(null);
        } else if (StringUtils.hasText(dto.getCode())) {
            registration = registrationRepository.findByCodeForUpdate(dto.getCode().trim()).orElse(null);
        }

        Instant now = Instant.now(appClock);
        CheckInContext context = CheckInContext.builder()
                .eventId(eventId)
                .qrToken(dto.getQrToken())
                .code(dto.getCode())
                .event(event)
                .registration(registration)
                .now(now)
                .build();
        ruleEngine.evaluate(context);

        stateMachine.assertTransition(RegistrationStatus.CONFIRMED, RegistrationStatus.CHECKED_IN);
        registration.setStatus(RegistrationStatus.CHECKED_IN);
        registration.setCheckedInAt(now);
        registration.setCheckedInBy(SecurityUtils.currentUserId().orElse(null));
        registration.markActive();
        Registration saved = registrationRepository.save(registration);

        ScanResultVO result = ScanResultVO.builder()
                .code(saved.getCode())
                .messageCode(MsgCode.MSG_30.getCode())
                .message(MsgCode.MSG_30.getMessage())
                .attendeeName(saved.getUser().getFullName())
                .status(saved.getStatus())
                .checkedInAt(saved.getCheckedInAt())
                .build();
        auditService.record(AuditAction.CHECK_IN, "REGISTRATION", saved.getId(), null, result);
        return result;
    }

    @Override
    public CheckInStatsVO stats(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new NotFoundException(MsgCode.MSG_07);
        }
        long checkedIn = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.CHECKED_IN);
        long confirmed = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.CONFIRMED);
        return CheckInStatsVO.builder()
                .eventId(eventId)
                .checkedIn(checkedIn)
                .confirmed(confirmed)
                .totalExpected(checkedIn + confirmed)
                .build();
    }

    private CheckInEventVO toEventVO(Event event) {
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
