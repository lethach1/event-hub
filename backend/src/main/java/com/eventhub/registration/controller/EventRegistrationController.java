package com.eventhub.registration.controller;

import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.util.TimeUtils;
import com.eventhub.registration.service.RegistrationService;
import com.eventhub.registration.vo.RegistrationDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Registration")
@RestController
@RequestMapping("/api/v1/events/{eventId}/registrations")
@RequiredArgsConstructor
public class EventRegistrationController {

    private final RegistrationService registrationService;

    @Operation(summary = "Đăng ký sự kiện (ATTENDEE)")
    @PostMapping
    @PreAuthorize("hasRole('ATTENDEE')")
    public ApiResponse<RegistrationDetailVO> register(@PathVariable Long eventId) {
        RegistrationDetailVO vo = registrationService.register(eventId);
        return switch (vo.getStatus()) {
            case CONFIRMED -> ApiResponse.ok(vo, MsgCode.MSG_13);
            case PENDING_PAYMENT -> ApiResponse.ok(vo, MsgCode.MSG_14, TimeUtils.hourMinuteDay(vo.getHoldExpiresAt()));
            case WAITLISTED -> ApiResponse.ok(vo, MsgCode.MSG_15, vo.getWaitlistPosition());
            default -> ApiResponse.ok(vo);
        };
    }
}
