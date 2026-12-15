package com.eventhub.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateProfileDTO {

    @NotBlank(message = "Họ tên bắt buộc")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
    private String fullName;

    @NotBlank(message = "Số điện thoại bắt buộc")
    @Size(max = 15)
    @Pattern(regexp = "^[0-9+()\\-\\s]{8,15}$", message = "Số điện thoại không hợp lệ")
    private String phone;
}
