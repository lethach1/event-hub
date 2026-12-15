package com.eventhub.registration.controller;

import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.api.PageResponse;
import com.eventhub.registration.dto.CancelRegistrationDTO;
import com.eventhub.registration.dto.MyRegistrationQueryDTO;
import com.eventhub.registration.service.RegistrationService;
import com.eventhub.registration.vo.RegistrationDetailVO;
import com.eventhub.registration.vo.RegistrationListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "My Registrations")
@RestController
@RequestMapping("/api/v1/my/registrations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ATTENDEE')")
public class MyRegistrationController {

    private final RegistrationService registrationService;

    @Operation(summary = "Danh sách vé của tôi")
    @GetMapping
    public ApiResponse<PageResponse<RegistrationListVO>> list(MyRegistrationQueryDTO query) {
        return ApiResponse.ok(registrationService.myRegistrations(query));
    }

    @Operation(summary = "Chi tiết vé theo mã")
    @GetMapping("/{code}")
    public ApiResponse<RegistrationDetailVO> detail(@PathVariable String code) {
        return ApiResponse.ok(registrationService.myRegistrationDetail(code));
    }

    @Operation(summary = "Hủy đăng ký / yêu cầu hoàn tiền")
    @PostMapping("/{code}/cancel")
    public ApiResponse<RegistrationDetailVO> cancel(@PathVariable String code,
                                                    @Valid @RequestBody(required = false) CancelRegistrationDTO dto) {
        return ApiResponse.ok(registrationService.cancel(code, dto == null ? new CancelRegistrationDTO() : dto));
    }

    @Operation(summary = "Rời danh sách chờ")
    @PostMapping("/{code}/leave-waitlist")
    public ApiResponse<RegistrationDetailVO> leaveWaitlist(@PathVariable String code) {
        return ApiResponse.ok(registrationService.leaveWaitlist(code));
    }
}
