package com.eventhub.registration.vo;

import com.eventhub.registration.entity.RegistrationStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class RegistrationListVO {

    private Long id;
    private String code;
    private Long eventId;
    private String eventTitle;
    private Instant eventStartAt;
    private Instant eventEndAt;
    private RegistrationStatus status;
    private Long amountDue;
    private Instant registeredAt;
    private Instant holdExpiresAt;
    private boolean canCancel;
    private boolean canFeedback;
}
