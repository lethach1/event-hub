package com.eventhub.registration.service;

import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;

import java.time.Instant;

/** Bản chụp để ghi audit_logs. Cố ý không chứa qr_token vì đó là bí mật của vé. */
public record RegistrationSnapshot(
        String code,
        Long eventId,
        RegistrationStatus status,
        Long amountDue,
        Instant holdExpiresAt,
        String cancelReason
) {
    public static RegistrationSnapshot of(Registration r) {
        return new RegistrationSnapshot(r.getCode(), r.getEvent().getId(), r.getStatus(), r.getAmountDue(),
                r.getHoldExpiresAt(), r.getCancelReason());
    }
}
