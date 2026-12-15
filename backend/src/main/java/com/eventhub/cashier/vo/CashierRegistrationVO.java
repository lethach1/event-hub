package com.eventhub.cashier.vo;

import com.eventhub.registration.entity.RegistrationStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CashierRegistrationVO {

    private Long id;
    private String code;
    private RegistrationStatus status;
    private Long amountDue;
    private Instant holdExpiresAt;
    private Instant registeredAt;
    private String attendeeName;
    private String attendeeEmail;
    private String attendeePhone;
    private Long eventId;
    private String eventTitle;
}
