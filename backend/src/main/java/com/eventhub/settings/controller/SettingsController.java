package com.eventhub.settings.controller;

import com.eventhub.common.api.ApiResponse;
import com.eventhub.settings.service.SettingsService;
import com.eventhub.settings.vo.OrganizationVO;
import com.eventhub.settings.vo.PaymentInfoVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Settings")
@RestController
@RequestMapping("/api/v1/settings")
@RequiredArgsConstructor
public class SettingsController {

    private final SettingsService settingsService;

    @Operation(summary = "Tên và địa chỉ đơn vị tổ chức (công khai)")
    @GetMapping("/organization")
    public ApiResponse<OrganizationVO> organization() {
        return ApiResponse.ok(settingsService.organization());
    }

    @Operation(summary = "Thông tin chuyển khoản trên vé")
    @GetMapping("/payment-info")
    public ApiResponse<PaymentInfoVO> paymentInfo() {
        return ApiResponse.ok(settingsService.paymentInfo());
    }
}
