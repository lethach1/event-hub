package com.eventhub.cashier.dto;

import com.eventhub.registration.entity.RegistrationStatus;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CashierSearchQueryDTO {

    /** Tìm trong mã đăng ký, họ tên, email, số điện thoại. */
    private String q;
    private Long eventId;
    /** Để trống thì lọc sẵn PENDING_PAYMENT (UC-12), trừ khi {@link #allStatuses} = true. */
    private RegistrationStatus status;
    private boolean allStatuses;
    private int page = 0;
    private int size = 20;
}
