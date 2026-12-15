package com.eventhub.event.controller;

import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.api.PageResponse;
import com.eventhub.event.dto.EventCancelDTO;
import com.eventhub.event.dto.EventCreateDTO;
import com.eventhub.event.dto.EventQueryDTO;
import com.eventhub.event.dto.EventUpdateDTO;
import com.eventhub.event.service.EventService;
import com.eventhub.event.vo.EventDetailVO;
import com.eventhub.event.vo.EventListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Admin Events")
@RestController
@RequestMapping("/api/v1/admin/events")
@RequiredArgsConstructor
public class AdminEventController {

    private final EventService eventService;

    @Operation(summary = "Danh sách sự kiện (Admin)")
    @GetMapping
    public ApiResponse<PageResponse<EventListVO>> list(EventQueryDTO query) {
        return ApiResponse.ok(eventService.listAdmin(query));
    }

    @Operation(summary = "Chi tiết sự kiện (Admin)")
    @GetMapping("/{id}")
    public ApiResponse<EventDetailVO> get(@PathVariable Long id) {
        return ApiResponse.ok(eventService.getAdminDetail(id));
    }

    @Operation(summary = "Tạo sự kiện (DRAFT)")
    @PostMapping
    public ApiResponse<EventDetailVO> create(@Valid @RequestBody EventCreateDTO dto) {
        return ApiResponse.ok(eventService.create(dto));
    }

    @Operation(summary = "Cập nhật sự kiện")
    @PutMapping("/{id}")
    public ApiResponse<EventDetailVO> update(@PathVariable Long id,
                                             @Valid @RequestBody EventUpdateDTO dto) {
        return ApiResponse.ok(eventService.update(id, dto));
    }

    @Operation(summary = "Đăng sự kiện (DRAFT/HIDDEN → PUBLISHED)")
    @PostMapping("/{id}/publish")
    public ApiResponse<EventDetailVO> publish(@PathVariable Long id) {
        return ApiResponse.ok(eventService.publish(id));
    }

    @Operation(summary = "Ẩn sự kiện (PUBLISHED → HIDDEN)")
    @PostMapping("/{id}/hide")
    public ApiResponse<EventDetailVO> hide(@PathVariable Long id) {
        return ApiResponse.ok(eventService.hide(id));
    }

    @Operation(summary = "Hủy sự kiện")
    @PostMapping("/{id}/cancel")
    public ApiResponse<EventDetailVO> cancel(@PathVariable Long id,
                                             @Valid @RequestBody EventCancelDTO dto) {
        return ApiResponse.ok(eventService.cancel(id, dto));
    }

    @Operation(summary = "Nhân bản sự kiện thành DRAFT mới")
    @PostMapping("/{id}/clone")
    public ApiResponse<EventDetailVO> cloneEvent(@PathVariable Long id) {
        return ApiResponse.ok(eventService.cloneEvent(id));
    }

    @Operation(summary = "Xóa sự kiện DRAFT chưa có đăng ký")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        eventService.delete(id);
        return ApiResponse.ok();
    }

    @Operation(summary = "Upload ảnh cover")
    @PostMapping(value = "/{id}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<EventDetailVO> uploadCover(@PathVariable Long id,
                                                  @RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(eventService.uploadCover(id, file));
    }
}
