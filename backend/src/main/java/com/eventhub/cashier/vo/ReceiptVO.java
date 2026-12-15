package com.eventhub.cashier.vo;

import com.eventhub.cashier.entity.PaymentMethod;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class ReceiptVO {

    private Long id;
    private String code;
    private String registrationCode;
    private Long amount;
    private PaymentMethod method;
    private String transactionRef;
    private String note;
    private String adjustmentNote;
    private Instant createdAt;
}
