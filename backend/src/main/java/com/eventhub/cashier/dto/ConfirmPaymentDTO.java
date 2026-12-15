package com.eventhub.cashier.dto;

import com.eventhub.cashier.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ConfirmPaymentDTO {

    @NotNull
    private PaymentMethod method;

    @Size(max = 100)
    private String transactionRef;

    @Size(max = 255)
    private String note;
}
