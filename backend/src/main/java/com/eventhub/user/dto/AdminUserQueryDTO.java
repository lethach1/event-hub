package com.eventhub.user.dto;

import com.eventhub.user.entity.UserRole;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminUserQueryDTO {

    private UserRole role;
    /** true = đang hoạt động, false = đang khóa, null = tất cả. */
    private Boolean isActive;
    /** Tìm trong họ tên, email, số điện thoại. */
    private String q;
    private int page = 0;
    private int size = 20;
}
