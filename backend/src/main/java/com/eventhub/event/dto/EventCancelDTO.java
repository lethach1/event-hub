package com.eventhub.event.dto;

import com.eventhub.common.validation.ValidationRules;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EventCancelDTO {

    @NotBlank(message = ValidationRules.CANCEL_REASON_MESSAGE)
    @Size(min = 5, max = 255, message = ValidationRules.CANCEL_REASON_MESSAGE + " (5–255 ký tự)")
    private String reason;

    public void setReason(String reason) {
        this.reason = ValidationRules.trim(reason);
    }
}
