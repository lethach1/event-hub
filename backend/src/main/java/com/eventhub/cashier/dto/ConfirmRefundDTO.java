package com.eventhub.cashier.dto;

import com.eventhub.cashier.entity.PaymentMethod;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ConfirmRefundDTO {

    @NotNull
    private PaymentMethod method;

    @NotNull
    @Min(0)
    private Long penaltyAmount = 0L;

    @Size(max = 255)
    private String penaltyReason;

    @Size(max = 100)
    private String transactionRef;

    @Size(max = 255)
    private String note;
}
