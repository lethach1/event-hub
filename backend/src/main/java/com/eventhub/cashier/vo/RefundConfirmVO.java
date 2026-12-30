package com.eventhub.cashier.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundConfirmVO {

    private CashierRegistrationVO registration;
    private PayoutVO payout;
}
