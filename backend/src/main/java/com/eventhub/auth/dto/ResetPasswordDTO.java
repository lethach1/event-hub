package com.eventhub.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResetPasswordDTO {

    @NotBlank(message = "Token bắt buộc")
    private String token;

    @NotBlank(message = "Mật khẩu mới bắt buộc")
    @Size(min = 8, max = 100, message = "Mật khẩu từ 8 đến 100 ký tự")
    private String newPassword;
}
