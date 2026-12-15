package com.eventhub.user.controller;

import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.api.PageResponse;
import com.eventhub.user.dto.ActiveStatusDTO;
import com.eventhub.user.dto.AdminUserCreateDTO;
import com.eventhub.user.dto.AdminUserQueryDTO;
import com.eventhub.user.service.AdminUserService;
import com.eventhub.user.vo.UserProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin Users")
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @Operation(summary = "Danh sách người dùng")
    @GetMapping
    public ApiResponse<PageResponse<UserProfileVO>> list(AdminUserQueryDTO query) {
        return ApiResponse.ok(adminUserService.list(query));
    }

    @Operation(summary = "Tạo người dùng (staff/attendee)")
    @PostMapping
    public ApiResponse<UserProfileVO> create(@Valid @RequestBody AdminUserCreateDTO dto) {
        return ApiResponse.ok(adminUserService.create(dto));
    }

    @Operation(summary = "Bật/tắt tài khoản")
    @PatchMapping("/{id}/active")
    public ApiResponse<UserProfileVO> setActive(@PathVariable Long id,
                                                @Valid @RequestBody ActiveStatusDTO dto) {
        return ApiResponse.ok(adminUserService.setActive(id, dto));
    }

    @Operation(summary = "Gỡ khóa đăng ký sự kiện miễn phí")
    @PatchMapping("/{id}/unblock-registration")
    public ApiResponse<UserProfileVO> unblock(@PathVariable Long id) {
        return ApiResponse.ok(adminUserService.unblockRegistration(id));
    }
}
