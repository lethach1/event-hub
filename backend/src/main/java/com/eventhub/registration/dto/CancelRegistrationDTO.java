package com.eventhub.registration.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CancelRegistrationDTO {

    @Size(max = 255, message = "Lý do hủy tối đa 255 ký tự")
    private String reason;
}
