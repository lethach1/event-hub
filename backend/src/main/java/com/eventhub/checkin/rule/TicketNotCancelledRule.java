package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;
import com.eventhub.registration.entity.RegistrationStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

@Component
@Order(4)
public class TicketNotCancelledRule implements CheckInRule {

    private static final Set<RegistrationStatus> DEAD = EnumSet.of(
            RegistrationStatus.CANCELLED,
            RegistrationStatus.EXPIRED,
            RegistrationStatus.REFUNDED,
            RegistrationStatus.REFUND_PENDING,
            RegistrationStatus.NO_SHOW,
            RegistrationStatus.WAITLISTED);

    @Override
    public Optional<MsgCode> evaluate(CheckInContext context) {
        if (DEAD.contains(context.getRegistration().getStatus())) {
            return Optional.of(MsgCode.MSG_35);
        }
        return Optional.empty();
    }
}
