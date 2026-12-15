package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;
import com.eventhub.event.entity.Event;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Component
@Order(7)
public class CheckInWindowRule implements CheckInRule {

    @Override
    public Optional<MsgCode> evaluate(CheckInContext context) {
        Event event = context.getEvent();
        Instant now = context.getNow();
        int minutes = event.getCheckinOpenMinutes() == null ? 60 : event.getCheckinOpenMinutes();
        Instant open = event.getStartAt().minus(minutes, ChronoUnit.MINUTES);
        Instant close = event.getEndAt();
        if (now.isBefore(open) || now.isAfter(close)) {
            return Optional.of(MsgCode.MSG_34);
        }
        return Optional.empty();
    }
}
