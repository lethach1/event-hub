package com.eventhub.cashier.vo;

import com.eventhub.registration.vo.RegistrationDetailVO;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundConfirmVO {

    private RegistrationDetailVO registration;
    private PayoutVO payout;
}
