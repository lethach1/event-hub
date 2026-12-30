package com.eventhub.user.dto;

import com.eventhub.common.validation.ValidationRules;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChangePasswordDTO {

    @NotBlank(message = "Mật khẩu hiện tại bắt buộc")
    private String currentPassword;

    @NotBlank(message = ValidationRules.PASSWORD_MESSAGE)
    @Pattern(regexp = ValidationRules.PASSWORD_REGEX, message = ValidationRules.PASSWORD_MESSAGE)
    @Size(max = ValidationRules.PASSWORD_MAX, message = ValidationRules.PASSWORD_MAX_MESSAGE)
    private String newPassword;

    /** Tùy chọn để tương thích client cũ; nếu gửi lên thì phải trùng {@link #newPassword}. */
    private String confirmPassword;
}
