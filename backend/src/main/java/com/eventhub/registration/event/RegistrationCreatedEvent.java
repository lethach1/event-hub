package com.eventhub.registration.event;

import com.eventhub.registration.entity.RegistrationStatus;

public record RegistrationCreatedEvent(
        Long registrationId,
        String recipientEmail,
        String registrationCode,
        String eventTitle,
        RegistrationStatus status
) {
}
