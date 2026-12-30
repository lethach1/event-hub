package com.eventhub.security;

import com.eventhub.common.util.HashUtils;
import com.eventhub.config.AppProperties;
import com.eventhub.user.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Date;

@Slf4j
@Service
public class JwtService {

    private static final int MIN_SECRET_BYTES = 32;
    private static final String CLAIM_CREDENTIAL = "cred";

    private final AppProperties appProperties;
    private final SecretKey signingKey;

    public JwtService(AppProperties appProperties) {
        this.appProperties = appProperties;
        this.signingKey = buildKey(appProperties.getJwt().getSecret());
    }

    public String generateToken(User user) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .claim(CLAIM_CREDENTIAL, credentialFingerprint(user))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + appProperties.getJwt().getExpirationMs()))
                .signWith(signingKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token).getPayload();
    }

    /** Token chỉ còn hiệu lực khi được cấp với đúng mật khẩu hiện tại của tài khoản. */
    public boolean matchesCurrentCredential(Claims claims, User user) {
        String claimed = claims.get(CLAIM_CREDENTIAL, String.class);
        return claimed != null && MessageDigest.isEqual(
                claimed.getBytes(StandardCharsets.UTF_8),
                credentialFingerprint(user).getBytes(StandardCharsets.UTF_8));
    }

    private static String credentialFingerprint(User user) {
        return HashUtils.sha256Hex(user.getPasswordHash()).substring(0, 16);
    }

    private static SecretKey buildKey(String secret) {
        if (!StringUtils.hasText(secret)) {
            log.warn("Chưa cấu hình APP_JWT_SECRET: dùng khóa ngẫu nhiên cho lần chạy này, "
                    + "mọi phiên đăng nhập sẽ hết hiệu lực khi khởi động lại.");
            return Jwts.SIG.HS256.key().build();
        }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("APP_JWT_SECRET phải dài tối thiểu " + MIN_SECRET_BYTES + " byte");
        }
        return Keys.hmacShaKeyFor(bytes);
    }
}
