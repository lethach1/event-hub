package com.eventhub.event.controller;

import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.api.PageResponse;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.service.EventRegistrationQueryService;
import com.eventhub.registration.vo.RegistrationAdminVO;
import com.eventhub.report.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "Admin Event Registrations")
@RestController
@RequestMapping("/api/v1/admin/events/{id}/registrations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminEventRegistrationController {

    private final EventRegistrationQueryService queryService;
    private final ReportService reportService;

    @Operation(summary = "Danh sách đăng ký theo sự kiện, lọc theo trạng thái")
    @GetMapping
    public ApiResponse<PageResponse<RegistrationAdminVO>> list(@PathVariable Long id,
                                                               @RequestParam(required = false) RegistrationStatus status,
                                                               @RequestParam(required = false) String q,
                                                               @RequestParam(defaultValue = "0") int page,
                                                               @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(queryService.list(id, status, q, page, size));
    }

    @Operation(summary = "Bộ đếm theo trạng thái")
    @GetMapping("/counts")
    public ApiResponse<Map<RegistrationStatus, Long>> counts(@PathVariable Long id) {
        return ApiResponse.ok(queryService.countByStatus(id));
    }

    @Operation(summary = "Xuất danh sách đăng ký Excel theo bộ lọc đang chọn")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@PathVariable Long id,
                                         @RequestParam(required = false) RegistrationStatus status,
                                         @RequestParam(required = false) String q) {
        byte[] body = reportService.exportEventRegistrationsXlsx(id, status, q);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=event-" + id + "-registrations.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(body);
    }
}
