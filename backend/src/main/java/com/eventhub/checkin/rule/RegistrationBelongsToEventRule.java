package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Order(3)
public class RegistrationBelongsToEventRule implements CheckInRule {

    @Override
    public Optional<MsgCode> evaluate(CheckInContext context) {
        if (!context.getRegistration().getEvent().getId().equals(context.getEventId())) {
            return Optional.of(MsgCode.MSG_32);
        }
        return Optional.empty();
    }
}
