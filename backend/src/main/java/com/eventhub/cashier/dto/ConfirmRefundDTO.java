package com.eventhub.cashier.dto;

import com.eventhub.cashier.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ConfirmRefundDTO {

    @NotNull(message = "Chọn hình thức trả")
    private PaymentMethod method;

    /** Mặc định 0đ. Khoảng hợp lệ kiểm tra ở service vì phụ thuộc số đã thu (MSG-22). */
    private Long penaltyAmount = 0L;

    @Size(max = 255, message = "Lý do phạt tối đa 255 ký tự")
    private String penaltyReason;

    @Size(max = 100, message = "Mã giao dịch tối đa 100 ký tự")
    private String transactionRef;
}
