package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;
import com.eventhub.event.entity.Event;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Order(2)
public class RegistrationBelongsToEventRule implements CheckInRule {

    @Override
    public Optional<CheckInFailure> evaluate(CheckInContext context) {
        Event ticketEvent = context.getRegistration().getEvent();
        return ticketEvent.getId().equals(context.getEvent().getId())
                ? Optional.empty()
                : Optional.of(new CheckInFailure(MsgCode.MSG_31, ticketEvent.getTitle()));
    }
}
