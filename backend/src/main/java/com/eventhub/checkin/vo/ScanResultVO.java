package com.eventhub.checkin.vo;

import com.eventhub.registration.entity.RegistrationStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class ScanResultVO {

    private String code;
    private String messageCode;
    private String message;
    private String attendeeName;
    private RegistrationStatus status;
    private Instant checkedInAt;
}
