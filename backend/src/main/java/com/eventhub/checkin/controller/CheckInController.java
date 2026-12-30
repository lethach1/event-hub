package com.eventhub.checkin.controller;

import com.eventhub.checkin.dto.ScanRequestDTO;
import com.eventhub.checkin.service.CheckInService;
import com.eventhub.checkin.vo.CheckInEventVO;
import com.eventhub.checkin.vo.CheckInStatsVO;
import com.eventhub.checkin.vo.ScanResultVO;
import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.msg.MsgCode;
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

import java.util.List;

@Tag(name = "Check-in")
@RestController
@RequestMapping("/api/v1/checkin")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CHECKIN','ADMIN')")
public class CheckInController {

    private final CheckInService checkInService;

    @Operation(summary = "Danh sách sự kiện đang/sắp check-in")
    @GetMapping("/events")
    public ApiResponse<List<CheckInEventVO>> listEvents() {
        return ApiResponse.ok(checkInService.listCheckInEvents());
    }

    @Operation(summary = "Quét QR / nhập mã để check-in")
    @PostMapping("/events/{eventId}/scan")
    public ApiResponse<ScanResultVO> scan(@PathVariable Long eventId,
                                          @Valid @RequestBody ScanRequestDTO dto) {
        return ApiResponse.ok(checkInService.scan(eventId, dto), MsgCode.MSG_37);
    }

    @Operation(summary = "Thống kê check-in theo sự kiện")
    @GetMapping("/events/{eventId}/stats")
    public ApiResponse<CheckInStatsVO> stats(@PathVariable Long eventId) {
        return ApiResponse.ok(checkInService.stats(eventId));
    }
}
