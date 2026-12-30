package com.eventhub.user.dto;

import com.eventhub.common.validation.ValidationRules;
import com.eventhub.user.entity.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** UC-21: Admin chỉ tạo tài khoản CASHIER hoặc CHECKIN. */
@Getter
@Setter
public class AdminUserCreateDTO {

    @NotBlank(message = ValidationRules.NAME_MESSAGE)
    @Size(min = 2, max = 100, message = ValidationRules.NAME_MESSAGE)
    private String fullName;

    @NotBlank(message = ValidationRules.EMAIL_MESSAGE)
    @Pattern(regexp = ValidationRules.EMAIL_REGEX, message = ValidationRules.EMAIL_MESSAGE)
    @Size(max = 150, message = ValidationRules.EMAIL_MESSAGE)
    private String email;

    @NotBlank(message = ValidationRules.PHONE_MESSAGE)
    @Pattern(regexp = ValidationRules.PHONE_REGEX, message = ValidationRules.PHONE_MESSAGE)
    private String phone;

    @NotBlank(message = ValidationRules.PASSWORD_MESSAGE)
    @Pattern(regexp = ValidationRules.PASSWORD_REGEX, message = ValidationRules.PASSWORD_MESSAGE)
    @Size(max = ValidationRules.PASSWORD_MAX, message = ValidationRules.PASSWORD_MAX_MESSAGE)
    private String password;

    @NotNull(message = "Chọn vai trò")
    private UserRole role;

    public void setFullName(String fullName) {
        this.fullName = ValidationRules.trim(fullName);
    }

    public void setEmail(String email) {
        this.email = ValidationRules.trim(email);
    }

    public void setPhone(String phone) {
        this.phone = ValidationRules.trim(phone);
    }
}
