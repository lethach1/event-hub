package com.eventhub.report.controller;

import com.eventhub.common.api.ApiResponse;
import com.eventhub.report.service.ReportService;
import com.eventhub.report.vo.DashboardVO;
import com.eventhub.report.vo.EventReportVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@Tag(name = "Admin Reports")
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminReportController {

    private final ReportService reportService;

    @Operation(summary = "Dashboard tổng quan")
    @GetMapping("/dashboard")
    public ApiResponse<DashboardVO> dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return ApiResponse.ok(reportService.dashboard(from, to));
    }

    @Operation(summary = "Báo cáo theo sự kiện")
    @GetMapping("/events/{id}/report")
    public ApiResponse<EventReportVO> eventReport(@PathVariable Long id) {
        return ApiResponse.ok(reportService.eventReport(id));
    }

    @Operation(summary = "Xuất báo cáo sự kiện Excel")
    @GetMapping("/events/{id}/report/export")
    public ResponseEntity<byte[]> exportReport(@PathVariable Long id) {
        byte[] body = reportService.exportEventReportXlsx(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=event-" + id + "-report.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(body);
    }
}
