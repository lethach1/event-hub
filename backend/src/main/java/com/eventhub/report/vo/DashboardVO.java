package com.eventhub.report.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DashboardVO {

    private long activeUsers;
    private long publishedEvents;
    private long totalRegistrations;
    private long checkedIn;
    private long receiptTotal;
    private long payoutRefundTotal;
    private long penaltyTotal;
    private long netRevenue;
}
