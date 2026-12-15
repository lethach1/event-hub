package com.eventhub.auth.vo;

import com.eventhub.user.vo.UserProfileVO;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AuthTokenVO {

    private String accessToken;
    private String tokenType;
    private long expiresInMs;
    private UserProfileVO user;
}
