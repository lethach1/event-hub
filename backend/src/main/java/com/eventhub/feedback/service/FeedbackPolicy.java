package com.eventhub.feedback.service;

import com.eventhub.event.entity.Event;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** BR-17: lượt CheckedIn, sự kiện bật đánh giá, trong 7 ngày sau giờ kết thúc. */
@Component
public class FeedbackPolicy {

    private static final int OPEN_DAYS = 7;

    public boolean isOpen(Registration registration, Instant now) {
        Event event = registration.getEvent();
        return registration.getStatus() == RegistrationStatus.CHECKED_IN
                && Boolean.TRUE.equals(event.getFeedbackEnabled())
                && !now.isBefore(event.getEndAt())
                && !now.isAfter(event.getEndAt().plus(OPEN_DAYS, ChronoUnit.DAYS));
    }
}
