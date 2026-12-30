package com.eventhub.event.controller;

import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.api.PageResponse;
import com.eventhub.event.dto.EventQueryDTO;
import com.eventhub.event.service.EventService;
import com.eventhub.feedback.vo.ReviewVO;
import com.eventhub.event.vo.EventDetailVO;
import com.eventhub.event.vo.EventListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Events")
@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @Operation(summary = "Danh sách sự kiện công khai (lọc + phân trang)")
    @GetMapping
    public ApiResponse<PageResponse<EventListVO>> list(EventQueryDTO query) {
        return ApiResponse.ok(eventService.listPublic(query));
    }

    @Operation(summary = "Chi tiết sự kiện công khai")
    @GetMapping("/{id}")
    public ApiResponse<EventDetailVO> detail(@PathVariable Long id) {
        return ApiResponse.ok(eventService.getPublicDetail(id));
    }

    @Operation(summary = "Nhận xét của người đã tham gia")
    @GetMapping("/{id}/reviews")
    public ApiResponse<PageResponse<ReviewVO>> reviews(@PathVariable Long id,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(eventService.reviews(id, page, size));
    }
}
