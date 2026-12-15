package com.eventhub.event.controller;

import com.eventhub.common.api.ApiResponse;
import com.eventhub.event.service.EventService;
import com.eventhub.event.vo.HomeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Home")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class HomeController {

    private final EventService eventService;

    @Operation(summary = "Trang chủ — sự kiện sắp diễn ra")
    @GetMapping("/home")
    public ApiResponse<HomeVO> home() {
        return ApiResponse.ok(eventService.home());
    }
}
