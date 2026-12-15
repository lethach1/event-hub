package com.eventhub.event.controller;

import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.api.PageResponse;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.mapper.RegistrationMapper;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.registration.vo.RegistrationListVO;
import com.eventhub.report.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin Event Registrations")
@RestController
@RequestMapping("/api/v1/admin/events/{id}/registrations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminEventRegistrationController {

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final RegistrationMapper registrationMapper;
    private final ReportService reportService;

    @Operation(summary = "Danh sách đăng ký theo sự kiện")
    @GetMapping
    public ApiResponse<PageResponse<RegistrationListVO>> list(@PathVariable Long id,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "20") int size) {
        if (!eventRepository.existsById(id)) {
            throw new NotFoundException(MsgCode.MSG_07);
        }
        Page<Registration> result = registrationRepository.findByEventId(
                id, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                        Sort.by(Sort.Direction.ASC, "registeredAt")));
        return ApiResponse.ok(PageResponse.of(
                result.getContent().stream().map(registrationMapper::toListVO).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements()));
    }

    @Operation(summary = "Xuất danh sách đăng ký Excel")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@PathVariable Long id) {
        byte[] body = reportService.exportEventRegistrationsXlsx(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=event-" + id + "-registrations.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(body);
    }
}
