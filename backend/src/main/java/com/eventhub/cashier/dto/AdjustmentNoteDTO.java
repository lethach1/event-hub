package com.eventhub.cashier.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdjustmentNoteDTO {

    @NotBlank(message = "Nhập ghi chú điều chỉnh")
    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
    private String adjustmentNote;
}
