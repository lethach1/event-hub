package com.eventhub.cashier.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CashierSearchQueryDTO {

    private String q;
    private int page = 0;
    private int size = 20;
}
