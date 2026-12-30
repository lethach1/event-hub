package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Order(1)
public class QrOrCodeExistsRule implements CheckInRule {

    @Override
    public Optional<CheckInFailure> evaluate(CheckInContext context) {
        return context.getRegistration() == null
                ? Optional.of(new CheckInFailure(MsgCode.MSG_30))
                : Optional.empty();
    }
}
