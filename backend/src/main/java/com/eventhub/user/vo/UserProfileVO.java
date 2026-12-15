package com.eventhub.user.vo;

import com.eventhub.user.entity.UserRole;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Builder
public class UserProfileVO {

    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private UserRole role;
    private Integer reputationPoint;
    private LocalDate blockedUntil;
    private Boolean isActive;
    private Instant createdAt;
}
