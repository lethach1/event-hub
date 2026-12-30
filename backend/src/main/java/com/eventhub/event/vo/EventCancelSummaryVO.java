package com.eventhub.event.vo;

/**
 * @param paidTickets        vé Confirmed đã thu tiền, sẽ chuyển RefundPending
 * @param refundTotal        tổng tiền phải hoàn cho các vé đó
 * @param otherRegistrations lượt còn lại sẽ chuyển Cancelled
 */
public record EventCancelSummaryVO(long paidTickets, long refundTotal, long otherRegistrations) {
}
