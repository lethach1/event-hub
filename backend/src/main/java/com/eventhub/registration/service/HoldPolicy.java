package com.eventhub.registration.service;

import com.eventhub.event.entity.Event;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** BR-05: hạn giữ chỗ = lúc giữ + số giờ của sự kiện, không vượt quá giờ bắt đầu. */
public final class HoldPolicy {

    private HoldPolicy() {
    }

    public static Instant expiresAt(Instant from, Event event) {
        Instant byHold = from.plus(event.getHoldHours(), ChronoUnit.HOURS);
        return byHold.isBefore(event.getStartAt()) ? byHold : event.getStartAt();
    }
}
