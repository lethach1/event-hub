package com.eventhub.event.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EventCancelDTO {

    @NotBlank(message = "Lý do hủy bắt buộc")
    @Size(max = 255)
    private String reason;
}
