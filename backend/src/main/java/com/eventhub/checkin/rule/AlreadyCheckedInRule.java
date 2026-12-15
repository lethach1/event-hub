package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;
import com.eventhub.registration.entity.RegistrationStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Order(5)
public class AlreadyCheckedInRule implements CheckInRule {

    @Override
    public Optional<MsgCode> evaluate(CheckInContext context) {
        if (context.getRegistration().getStatus() == RegistrationStatus.CHECKED_IN) {
            return Optional.of(MsgCode.MSG_31);
        }
        return Optional.empty();
    }
}
