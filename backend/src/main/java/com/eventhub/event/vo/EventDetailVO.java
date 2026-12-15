package com.eventhub.event.vo;

import com.eventhub.event.entity.EventFormat;
import com.eventhub.event.entity.EventStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class EventDetailVO {

    private Long id;
    private String title;
    private String description;
    private String coverImage;
    private Long categoryId;
    private String categoryName;
    private EventFormat format;
    private String location;
    private String onlineLink;
    private Instant startAt;
    private Instant endAt;
    private Instant registerOpenAt;
    private Instant registerCloseAt;
    private Long ticketPrice;
    private Integer capacity;
    private Long seatsUsed;
    private Long seatsLeft;
    private Integer holdHours;
    private Boolean waitlistEnabled;
    private Boolean reminderEnabled;
    private Integer reminderHours1;
    private Integer reminderHours2;
    private Boolean selfCancelEnabled;
    private Integer selfCancelBeforeHours;
    private Integer checkinOpenMinutes;
    private Boolean feedbackEnabled;
    private Boolean noshowPenaltyEnabled;
    private EventStatus status;
    private String cancelReason;
    private Instant createdAt;
    private Instant updatedAt;
}
