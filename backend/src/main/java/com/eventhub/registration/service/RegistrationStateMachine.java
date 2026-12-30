package com.eventhub.registration.service;

import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.registration.entity.RegistrationStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class RegistrationStateMachine {

    private final Map<RegistrationStatus, Set<RegistrationStatus>> transitions = new EnumMap<>(RegistrationStatus.class);

    public RegistrationStateMachine() {
        transitions.put(RegistrationStatus.WAITLISTED, EnumSet.of(
                RegistrationStatus.CONFIRMED, RegistrationStatus.PENDING_PAYMENT, RegistrationStatus.CANCELLED));
        transitions.put(RegistrationStatus.PENDING_PAYMENT, EnumSet.of(
                RegistrationStatus.CONFIRMED, RegistrationStatus.EXPIRED, RegistrationStatus.CANCELLED));
        transitions.put(RegistrationStatus.CONFIRMED, EnumSet.of(
                RegistrationStatus.CANCELLED, RegistrationStatus.REFUND_PENDING,
                RegistrationStatus.CHECKED_IN, RegistrationStatus.NO_SHOW));
        transitions.put(RegistrationStatus.REFUND_PENDING, EnumSet.of(RegistrationStatus.REFUNDED));
        // Chỉ khi Admin hủy sự kiện (BR-13); khách tự hủy bị SelfCancelPolicy chặn
        transitions.put(RegistrationStatus.CHECKED_IN, EnumSet.of(
                RegistrationStatus.CANCELLED, RegistrationStatus.REFUND_PENDING));
        transitions.put(RegistrationStatus.NO_SHOW, EnumSet.noneOf(RegistrationStatus.class));
        transitions.put(RegistrationStatus.CANCELLED, EnumSet.noneOf(RegistrationStatus.class));
        transitions.put(RegistrationStatus.EXPIRED, EnumSet.noneOf(RegistrationStatus.class));
        transitions.put(RegistrationStatus.REFUNDED, EnumSet.noneOf(RegistrationStatus.class));
    }

    public void assertTransition(RegistrationStatus from, RegistrationStatus to) {
        Set<RegistrationStatus> allowed = transitions.getOrDefault(from, EnumSet.noneOf(RegistrationStatus.class));
        if (!allowed.contains(to)) {
            throw new BusinessException(MsgCode.REGISTRATION_INVALID_STATE);
        }
    }
}
