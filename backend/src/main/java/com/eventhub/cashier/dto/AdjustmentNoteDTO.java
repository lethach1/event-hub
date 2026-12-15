package com.eventhub.cashier.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdjustmentNoteDTO {

    @NotBlank
    @Size(max = 500)
    private String adjustmentNote;
}
