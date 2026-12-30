package com.eventhub.report.vo;

import com.eventhub.event.entity.EventStatus;
import com.eventhub.registration.entity.RegistrationStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.Map;

@Getter
@Builder
public class EventReportVO {

    private Long eventId;
    private String title;
    private EventStatus eventStatus;
    private Instant startAt;
    private Instant endAt;
    private long capacity;
    private long seatsUsed;
    private Map<RegistrationStatus, Long> statusCounts;
    private long totalRegistrations;
    private long confirmed;
    private long checkedIn;
    private long noShow;
    /** Số người hủy: Cancelled + RefundPending + Refunded. */
    private long cancelled;
    private long waitlisted;
    private Double checkInRate;
    private long receiptTotal;
    private long refundTotal;
    private long penaltyTotal;
    private long netRevenue;
    private Double averageRating;
    private long reviewCount;
}
