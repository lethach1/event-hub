package com.eventhub.report.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class EventReportVO {

    private Long eventId;
    private String title;
    private long capacity;
    private long seatsUsed;
    private long confirmed;
    private long checkedIn;
    private long noShow;
    private long cancelled;
    private long waitlisted;
    private Double checkInRate;
    private long receiptTotal;
    private long refundTotal;
    private long penaltyTotal;
    private long netRevenue;
}
