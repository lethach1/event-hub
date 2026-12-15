package com.eventhub.event.dto;

import com.eventhub.event.entity.EventFormat;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;

@Getter
@Setter
public class EventQueryDTO {

    private Long categoryId;
    private EventFormat format;
    private Boolean freeOnly;
    private Boolean paidOnly;
    private Boolean hasSeats;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant from;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant to;

    private String q;

    private int page = 0;
    private int size = 12;
}
