package com.eventhub.registration.service;

import com.eventhub.event.entity.Event;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** BR-09: chỉ tự hủy khi sự kiện cho phép và còn trước hạn chót. Rời danh sách chờ không bị giới hạn. */
@Component
public class SelfCancelPolicy {

    public boolean isCancellableStatus(RegistrationStatus status) {
        return status == RegistrationStatus.WAITLISTED
                || status == RegistrationStatus.PENDING_PAYMENT
                || status == RegistrationStatus.CONFIRMED;
    }

    public boolean withinPolicy(Registration registration, Instant now) {
        if (registration.getStatus() == RegistrationStatus.WAITLISTED) {
            return true;
        }
        Event event = registration.getEvent();
        return Boolean.TRUE.equals(event.getSelfCancelEnabled()) && now.isBefore(deadline(event));
    }

    public boolean canCancel(Registration registration, Instant now) {
        return isCancellableStatus(registration.getStatus()) && withinPolicy(registration, now);
    }

    public Instant deadline(Event event) {
        return event.getStartAt().minus(event.getSelfCancelBeforeHours(), ChronoUnit.HOURS);
    }
}
