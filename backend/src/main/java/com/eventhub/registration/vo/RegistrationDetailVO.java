package com.eventhub.registration.vo;

import com.eventhub.registration.entity.RegistrationStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class RegistrationDetailVO {

    private Long id;
    private String code;
    private String qrToken;
    private Long eventId;
    private String eventTitle;
    private Instant eventStartAt;
    private Instant eventEndAt;
    private String eventLocation;
    private Long ticketPrice;
    private RegistrationStatus status;
    private Long amountDue;
    private Instant holdExpiresAt;
    private Instant registeredAt;
    private Instant checkedInAt;
    private String cancelReason;
    private Instant createdAt;
}
