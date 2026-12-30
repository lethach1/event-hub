package com.eventhub.registration.vo;

import com.eventhub.registration.entity.RegistrationStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/** Các cột của bảng Người đăng ký (UC-19); file Excel dùng đúng các cột này. */
@Getter
@Builder
public class RegistrationAdminVO {

    private Long id;
    private String code;
    private String attendeeName;
    private String attendeeEmail;
    private String attendeePhone;
    private RegistrationStatus status;
    private Long amountDue;
    private String receiptCode;
    private Instant registeredAt;
    private Instant checkedInAt;
}
