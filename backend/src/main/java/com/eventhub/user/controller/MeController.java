package com.eventhub.user.controller;

import com.eventhub.auth.vo.AuthTokenVO;
import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.user.dto.ChangePasswordDTO;
import com.eventhub.user.dto.UpdateProfileDTO;
import com.eventhub.user.service.UserService;
import com.eventhub.user.vo.UserProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Me")
@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class MeController {

    private final UserService userService;

    @Operation(summary = "Xem hồ sơ của tôi")
    @GetMapping
    public ApiResponse<UserProfileVO> me() {
        return ApiResponse.ok(userService.getCurrentProfile());
    }

    @Operation(summary = "Cập nhật họ tên và số điện thoại")
    @PutMapping
    public ApiResponse<UserProfileVO> update(@Valid @RequestBody UpdateProfileDTO dto) {
        return ApiResponse.ok(userService.updateCurrentProfile(dto), MsgCode.MSG_07);
    }

    @Operation(summary = "Đổi mật khẩu")
    @PutMapping("/password")
    public ApiResponse<AuthTokenVO> changePassword(@Valid @RequestBody ChangePasswordDTO dto) {
        return ApiResponse.ok(userService.changePassword(dto), MsgCode.MSG_07);
    }
}
