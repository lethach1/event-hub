package com.eventhub.registration.entity;

import java.util.EnumSet;
import java.util.Set;

public enum RegistrationStatus {
    WAITLISTED,
    PENDING_PAYMENT,
    CONFIRMED,
    CHECKED_IN,
    NO_SHOW,
    CANCELLED,
    EXPIRED,
    REFUND_PENDING,
    REFUNDED;

    public static final Set<RegistrationStatus> ACTIVE = EnumSet.of(
            WAITLISTED, PENDING_PAYMENT, CONFIRMED, CHECKED_IN, REFUND_PENDING);

    public static final Set<RegistrationStatus> SEAT_HOLDING = EnumSet.of(
            PENDING_PAYMENT, CONFIRMED, CHECKED_IN);

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    public boolean holdsSeat() {
        return SEAT_HOLDING.contains(this);
    }
}
