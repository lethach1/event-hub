package com.eventhub.cashier.vo;

import com.eventhub.cashier.entity.PaymentMethod;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class LedgerItemVO {

    /** PT or PC */
    private String voucherType;
    private String voucherCode;
    private String registrationCode;
    private Long amount;
    private Long penaltyAmount;
    private Long refundAmount;
    private PaymentMethod method;
    private String adjustmentNote;
    private Instant createdAt;
}
