package com.eventhub.registration.dto;

import com.eventhub.registration.entity.RegistrationStatus;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MyRegistrationQueryDTO {

    private RegistrationStatus status;
    private int page = 0;
    private int size = 20;
}
