package com.eventhub.common.util;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

public final class TimeUtils {

    public static final ZoneId APP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private TimeUtils() {
    }

    public static Instant now(Clock clock) {
        return Instant.now(clock);
    }

    public static LocalDate today(Clock clock) {
        return LocalDate.now(clock.withZone(APP_ZONE));
    }
}
