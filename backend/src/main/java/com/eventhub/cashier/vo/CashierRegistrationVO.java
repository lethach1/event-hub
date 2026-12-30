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

    private String receiptCode;
    private Long amountReceived;
    private String cancelReason;
    private String cancelledByName;
    private Boolean cancelledByOrganizer;
    /** BR-13: sự kiện do Admin hủy thì tiền phạt khóa ở 0đ. */
    private boolean penaltyLocked;
}
