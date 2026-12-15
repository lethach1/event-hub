package com.eventhub.checkin.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CheckInStatsVO {

    private Long eventId;
    private long checkedIn;
    private long confirmed;
    private long totalExpected;
}
