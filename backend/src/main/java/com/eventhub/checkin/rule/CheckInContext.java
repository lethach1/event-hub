package com.eventhub.checkin.rule;

import com.eventhub.event.entity.Event;
import com.eventhub.registration.entity.Registration;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CheckInContext {

    private final Long eventId;
    private final String qrToken;
    private final String code;
    private final Event event;
    private final Registration registration;
    private final Instant now;
}
