package com.eventhub.common.util;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class TimeUtils {

    public static final ZoneId APP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(APP_ZONE);
    private static final DateTimeFormatter TIME_DAY = DateTimeFormatter.ofPattern("HH:mm dd/MM").withZone(APP_ZONE);
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy").withZone(APP_ZONE);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private TimeUtils() {
    }

    public static LocalDate today(Clock clock) {
        return LocalDate.now(clock.withZone(APP_ZONE));
    }

    /** hh:mm nếu cùng ngày với {@code now}, ngược lại kèm ngày để không gây hiểu nhầm. */
    public static String hourMinute(Instant value, Instant now) {
        boolean sameDay = value.atZone(APP_ZONE).toLocalDate().equals(now.atZone(APP_ZONE).toLocalDate());
        return (sameDay ? TIME : TIME_DAY).format(value);
    }

    public static String hourMinuteDay(Instant value) {
        return TIME_DAY.format(value);
    }

    public static String full(Instant value) {
        return value == null ? "" : FULL.format(value);
    }

    public static String date(LocalDate value) {
        return value == null ? "" : DATE.format(value);
    }
}
