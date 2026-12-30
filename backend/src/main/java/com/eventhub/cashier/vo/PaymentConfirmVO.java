package com.eventhub.cashier.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PaymentConfirmVO {

    private CashierRegistrationVO registration;
    private ReceiptVO receipt;
}
