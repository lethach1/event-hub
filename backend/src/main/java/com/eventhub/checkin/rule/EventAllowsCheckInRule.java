package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;
import com.eventhub.event.entity.EventStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

@Component
@Order(2)
public class EventAllowsCheckInRule implements CheckInRule {

    private static final Set<EventStatus> ALLOWED = EnumSet.of(
            EventStatus.PUBLISHED, EventStatus.ONGOING);

    @Override
    public Optional<MsgCode> evaluate(CheckInContext context) {
        if (context.getEvent() == null || !ALLOWED.contains(context.getEvent().getStatus())) {
            return Optional.of(MsgCode.MSG_37);
        }
        return Optional.empty();
    }
}
