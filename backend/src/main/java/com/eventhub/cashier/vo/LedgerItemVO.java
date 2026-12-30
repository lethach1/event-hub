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
    private Long eventId;
    private String eventTitle;
    private String attendeeName;
    private String attendeeEmail;
    /** PT: số tiền thu. PC: số đã thu ban đầu. */
    private Long amount;
    private Long penaltyAmount;
    private Long refundAmount;
    private String penaltyReason;
    /** Phiếu thu gốc, chỉ có ở phiếu chi. */
    private String receiptCode;
    private PaymentMethod method;
    private String transactionRef;
    private String note;
    private String adjustmentNote;
    private String adjustedByName;
    private Instant adjustedAt;
    private String createdByName;
    private Instant createdAt;
}
