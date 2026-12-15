package com.eventhub.user.dto;

import com.eventhub.user.entity.UserRole;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminUserQueryDTO {

    private UserRole role;
    private int page = 0;
    private int size = 20;
}
