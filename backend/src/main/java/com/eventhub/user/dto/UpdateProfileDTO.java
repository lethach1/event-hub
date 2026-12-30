package com.eventhub.user.dto;

import com.eventhub.common.validation.ValidationRules;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateProfileDTO {

    @NotBlank(message = ValidationRules.NAME_MESSAGE)
    @Size(min = 2, max = 100, message = ValidationRules.NAME_MESSAGE)
    private String fullName;

    @NotBlank(message = ValidationRules.PHONE_MESSAGE)
    @Pattern(regexp = ValidationRules.PHONE_REGEX, message = ValidationRules.PHONE_MESSAGE)
    private String phone;

    public void setFullName(String fullName) {
        this.fullName = ValidationRules.trim(fullName);
    }

    public void setPhone(String phone) {
        this.phone = ValidationRules.trim(phone);
    }
}
