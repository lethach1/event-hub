package com.eventhub.event.vo;

import com.eventhub.event.entity.EventFormat;
import com.eventhub.event.entity.EventStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class EventListVO {

    private Long id;
    private String title;
    private String coverImage;
    private Long categoryId;
    private String categoryName;
    private EventFormat format;
    private String location;
    private Instant startAt;
    private Instant endAt;
    private Long ticketPrice;
    private Integer capacity;
    private Long seatsUsed;
    private Long seatsLeft;
    private Instant registerCloseAt;
    private EventStatus status;
}
