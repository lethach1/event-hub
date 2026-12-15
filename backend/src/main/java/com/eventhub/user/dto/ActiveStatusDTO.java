package com.eventhub.user.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ActiveStatusDTO {

    @NotNull
    private Boolean isActive;
}
