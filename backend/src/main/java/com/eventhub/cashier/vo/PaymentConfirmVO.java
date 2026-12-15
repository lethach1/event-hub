package com.eventhub.cashier.vo;

import com.eventhub.registration.vo.RegistrationDetailVO;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PaymentConfirmVO {

    private RegistrationDetailVO registration;
    private ReceiptVO receipt;
}
