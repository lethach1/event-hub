package com.eventhub.feedback.controller;

import com.eventhub.common.api.ApiResponse;
import com.eventhub.feedback.dto.FeedbackCreateDTO;
import com.eventhub.feedback.service.FeedbackService;
import com.eventhub.feedback.vo.FeedbackVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Feedback")
@RestController
@RequestMapping("/api/v1/my/registrations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ATTENDEE')")
public class FeedbackController {

    private final FeedbackService feedbackService;

    @Operation(summary = "Gửi đánh giá sau check-in")
    @PostMapping("/{code}/feedback")
    public ApiResponse<FeedbackVO> submit(@PathVariable String code,
                                          @Valid @RequestBody FeedbackCreateDTO dto) {
        return ApiResponse.ok(feedbackService.submit(code, dto));
    }
}
