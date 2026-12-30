package com.eventhub.cashier.dto;

import com.eventhub.cashier.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ConfirmPaymentDTO {

    @NotNull(message = "Chọn hình thức thu")
    private PaymentMethod method;

    @Size(max = 100, message = "Mã giao dịch tối đa 100 ký tự")
    private String transactionRef;

    @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
    private String note;
}
