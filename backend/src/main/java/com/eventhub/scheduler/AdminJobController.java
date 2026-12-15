package com.eventhub.scheduler;

import com.eventhub.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "Admin Jobs")
@RestController
@RequestMapping("/api/v1/admin/jobs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminJobController {

    private final SchedulerJobService schedulerJobService;

    @Operation(summary = "Chạy thủ công scheduler UC-25 (demo)")
    @PostMapping("/run")
    public ApiResponse<Map<String, Integer>> run() {
        return ApiResponse.ok(schedulerJobService.runAll());
    }
}
