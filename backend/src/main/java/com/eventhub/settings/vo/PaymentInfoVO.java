package com.eventhub.settings.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PaymentInfoVO {

    private String orgName;
    private String orgAddress;
    private String bankName;
    private String accountNo;
    private String accountName;
    private String transferNoteTemplate;
}
