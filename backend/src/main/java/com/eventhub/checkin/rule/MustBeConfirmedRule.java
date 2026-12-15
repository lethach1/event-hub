package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;
import com.eventhub.registration.entity.RegistrationStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Order(6)
public class MustBeConfirmedRule implements CheckInRule {

    @Override
    public Optional<MsgCode> evaluate(CheckInContext context) {
        if (context.getRegistration().getStatus() != RegistrationStatus.CONFIRMED) {
            return Optional.of(MsgCode.MSG_33);
        }
        return Optional.empty();
    }
}
