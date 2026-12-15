package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Order(1)
public class QrOrCodeExistsRule implements CheckInRule {

    @Override
    public Optional<MsgCode> evaluate(CheckInContext context) {
        if (context.getRegistration() == null) {
            return Optional.of(MsgCode.MSG_36);
        }
        return Optional.empty();
    }
}
