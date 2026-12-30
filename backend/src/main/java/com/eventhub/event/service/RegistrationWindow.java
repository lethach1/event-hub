package com.eventhub.event.service;

import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;

import java.time.Instant;

/** BR-01: sự kiện Published và đang trong khoảng mở đăng ký – đóng đăng ký. */
public final class RegistrationWindow {

    private RegistrationWindow() {
    }

    public static boolean isOpen(Event event, Instant now) {
        if (event.getStatus() != EventStatus.PUBLISHED || event.getStartAt() == null) {
            return false;
        }
        Instant close = event.getRegisterCloseAt() != null ? event.getRegisterCloseAt() : event.getStartAt();
        boolean opened = event.getRegisterOpenAt() == null || !now.isBefore(event.getRegisterOpenAt());
        return opened && now.isBefore(close);
    }
}
