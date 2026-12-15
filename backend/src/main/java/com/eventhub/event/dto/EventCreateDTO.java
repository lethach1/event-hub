package com.eventhub.event.dto;

import com.eventhub.event.entity.EventFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class EventCreateDTO {

    @NotBlank
    @Size(max = 200)
    private String title;

    private String description;

    @NotNull
    private Long categoryId;

    @NotNull
    private EventFormat format = EventFormat.OFFLINE;

    @Size(max = 255)
    private String location;

    @Size(max = 255)
    private String onlineLink;

    @NotNull
    private Instant startAt;

    @NotNull
    private Instant endAt;

    private Instant registerOpenAt;
    private Instant registerCloseAt;

    @NotNull
    @Min(0)
    private Long ticketPrice = 0L;

    @NotNull
    @Min(1)
    private Integer capacity;

    @Min(1)
    @Max(168)
    private Integer holdHours = 48;

    private Boolean waitlistEnabled = true;
    private Boolean reminderEnabled = true;

    @Min(1)
    @Max(168)
    private Integer reminderHours1 = 24;

    @Min(1)
    @Max(168)
    private Integer reminderHours2;

    private Boolean selfCancelEnabled = true;

    @Min(0)
    private Integer selfCancelBeforeHours = 0;

    @Min(0)
    private Integer checkinOpenMinutes = 60;

    private Boolean feedbackEnabled = true;
    private Boolean noshowPenaltyEnabled = true;
}
