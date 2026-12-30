package com.eventhub.auth.service;

import com.eventhub.auth.vo.AuthTokenVO;
import com.eventhub.config.AppProperties;
import com.eventhub.security.JwtService;
import com.eventhub.user.entity.User;
import com.eventhub.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TokenIssuer {

    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final AppProperties appProperties;

    public AuthTokenVO issue(User user) {
        return AuthTokenVO.builder()
                .accessToken(jwtService.generateToken(user))
                .tokenType("Bearer")
                .expiresInMs(appProperties.getJwt().getExpirationMs())
                .user(userMapper.toProfileVO(user))
                .build();
    }
}
