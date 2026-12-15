package com.eventhub.checkin.vo;

import com.eventhub.event.entity.EventStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CheckInEventVO {

    private Long id;
    private String title;
    private Instant startAt;
    private Instant endAt;
    private EventStatus status;
    private Integer checkinOpenMinutes;
}
