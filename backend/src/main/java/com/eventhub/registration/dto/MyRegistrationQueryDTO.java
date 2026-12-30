package com.eventhub.registration.dto;

import com.eventhub.registration.entity.RegistrationStatus;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MyRegistrationQueryDTO {

    /** Hai tab của UC-09. */
    public enum Group {
        ACTIVE,
        HISTORY
    }

    private RegistrationStatus status;
    /** Bỏ qua khi đã truyền {@link #status}. */
    private Group group;
    private int page = 0;
    private int size = 20;
}
