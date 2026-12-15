package com.eventhub.cashier.vo;

import com.eventhub.cashier.entity.PaymentMethod;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class PayoutVO {

    private Long id;
    private String code;
    private String registrationCode;
    private String receiptCode;
    private Long amountReceived;
    private Long penaltyAmount;
    private Long refundAmount;
    private String penaltyReason;
    private PaymentMethod method;
    private String transactionRef;
    private String adjustmentNote;
    private Instant createdAt;
}
