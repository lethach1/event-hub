package com.eventhub.auth.controller;

import com.eventhub.auth.dto.ForgotPasswordDTO;
import com.eventhub.auth.dto.LoginDTO;
import com.eventhub.auth.dto.RegisterDTO;
import com.eventhub.auth.dto.ResetPasswordDTO;
import com.eventhub.auth.service.AuthService;
import com.eventhub.auth.vo.AuthTokenVO;
import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.msg.MsgCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "Auth")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Đăng ký tài khoản (ATTENDEE) và nhận JWT")
    @PostMapping("/register")
    public ApiResponse<AuthTokenVO> register(@Valid @RequestBody RegisterDTO dto) {
        return ApiResponse.ok(authService.register(dto));
    }

    @Operation(summary = "Đăng nhập bằng email và mật khẩu")
    @PostMapping("/login")
    public ApiResponse<AuthTokenVO> login(@Valid @RequestBody LoginDTO dto) {
        return ApiResponse.ok(authService.login(dto));
    }

    @Operation(summary = "Quên mật khẩu — gửi token đặt lại (dev: log console)")
    @PostMapping("/forgot-password")
    public ApiResponse<Map<String, String>> forgotPassword(@Valid @RequestBody ForgotPasswordDTO dto) {
        authService.forgotPassword(dto);
        return ApiResponse.ok(Map.of("message", MsgCode.MSG_05.getMessage()), MsgCode.MSG_05);
    }

    @Operation(summary = "Đặt lại mật khẩu bằng token")
    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordDTO dto) {
        authService.resetPassword(dto);
        return ApiResponse.ok();
    }
}
