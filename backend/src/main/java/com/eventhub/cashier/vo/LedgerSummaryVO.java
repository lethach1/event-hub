package com.eventhub.cashier.vo;

import lombok.Builder;
import lombok.Getter;

/** Tổng theo bộ lọc hiện tại, không phụ thuộc trang đang xem (UC-15). */
@Getter
@Builder
public class LedgerSummaryVO {

    private long receiptTotal;
    private long refundTotal;
    private long penaltyTotal;
    /** Tổng thu − tổng thực hoàn. */
    private long balance;
}
