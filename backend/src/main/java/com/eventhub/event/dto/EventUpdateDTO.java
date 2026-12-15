package com.eventhub.event.dto;

import com.eventhub.event.entity.EventFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class EventUpdateDTO {

    @Size(max = 200)
    private String title;

    private String description;

    private Long categoryId;

    private EventFormat format;

    @Size(max = 255)
    private String location;

    @Size(max = 255)
    private String onlineLink;

    private Instant startAt;
    private Instant endAt;
    private Instant registerOpenAt;
    private Instant registerCloseAt;

    @Min(0)
    private Long ticketPrice;

    @Min(1)
    private Integer capacity;

    @Min(1)
    @Max(168)
    private Integer holdHours;

    private Boolean waitlistEnabled;
    private Boolean reminderEnabled;

    @Min(1)
    @Max(168)
    private Integer reminderHours1;

    @Min(1)
    @Max(168)
    private Integer reminderHours2;

    private Boolean selfCancelEnabled;

    @Min(0)
    private Integer selfCancelBeforeHours;

    @Min(0)
    private Integer checkinOpenMinutes;

    private Boolean feedbackEnabled;
    private Boolean noshowPenaltyEnabled;
}
