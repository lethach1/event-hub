package com.eventhub.auth.service.impl;

import com.eventhub.auth.dto.ForgotPasswordDTO;
import com.eventhub.auth.dto.LoginDTO;
import com.eventhub.auth.dto.RegisterDTO;
import com.eventhub.auth.dto.ResetPasswordDTO;
import com.eventhub.auth.entity.PasswordResetToken;
import com.eventhub.auth.repo.PasswordResetTokenRepository;
import com.eventhub.auth.service.AuthService;
import com.eventhub.auth.vo.AuthTokenVO;
import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.security.EventHubPrincipal;
import com.eventhub.common.util.HashUtils;
import com.eventhub.config.AppProperties;
import com.eventhub.notification.EmailService;
import com.eventhub.security.JwtService;
import com.eventhub.user.entity.User;
import com.eventhub.user.entity.UserRole;
import com.eventhub.user.mapper.UserMapper;
import com.eventhub.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final AppProperties appProperties;
    private final EmailService emailService;
    private final Clock appClock;

    @Override
    @Transactional
    public AuthTokenVO register(RegisterDTO dto) {
        String email = dto.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(MsgCode.MSG_03);
        }

        User user = new User();
        user.setFullName(dto.getFullName().trim());
        user.setEmail(email);
        user.setPhone(dto.getPhone().trim());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setRole(UserRole.ATTENDEE);
        user.setReputationPoint(0);
        user.setIsActive(true);

        User saved = userRepository.save(user);
        saved.setCreatedBy(saved.getId());
        saved.setUpdatedBy(saved.getId());
        saved = userRepository.save(saved);

        return issueToken(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthTokenVO login(LoginDTO dto) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            dto.getEmail().trim().toLowerCase(),
                            dto.getPassword()));
            EventHubPrincipal principal = (EventHubPrincipal) authentication.getPrincipal();
            User user = userRepository.findById(principal.getUserId())
                    .orElseThrow(() -> new BusinessException(MsgCode.MSG_02));
            if (!Boolean.TRUE.equals(user.getIsActive())) {
                throw new BusinessException(MsgCode.MSG_04);
            }
            return issueToken(user);
        } catch (DisabledException ex) {
            throw new BusinessException(MsgCode.MSG_04);
        } catch (BadCredentialsException ex) {
            throw new BusinessException(MsgCode.MSG_02);
        }
    }

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordDTO dto) {
        String email = dto.getEmail().trim().toLowerCase();
        userRepository.findByEmail(email).ifPresent(user -> {
            if (!Boolean.TRUE.equals(user.getIsActive())) {
                return;
            }
            String rawToken = HashUtils.randomTokenHex(32);
            PasswordResetToken resetToken = new PasswordResetToken();
            resetToken.setUser(user);
            resetToken.setTokenHash(HashUtils.sha256Hex(rawToken));
            resetToken.setExpiresAt(Instant.now(appClock).plus(60, ChronoUnit.MINUTES));
            passwordResetTokenRepository.save(resetToken);
            emailService.sendPasswordReset(user.getEmail(), rawToken);
        });
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordDTO dto) {
        String tokenHash = HashUtils.sha256Hex(dto.getToken().trim());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BusinessException(MsgCode.MSG_05));

        Instant now = Instant.now(appClock);
        if (resetToken.getUsedAt() != null) {
            throw new BusinessException(MsgCode.MSG_39);
        }
        if (resetToken.getExpiresAt().isBefore(now)) {
            throw new BusinessException(MsgCode.MSG_05);
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
        user.setUpdatedBy(user.getId());
        userRepository.save(user);

        resetToken.setUsedAt(now);
        resetToken.setUpdatedBy(user.getId());
        passwordResetTokenRepository.save(resetToken);
    }

    private AuthTokenVO issueToken(User user) {
        EventHubPrincipal principal = new EventHubPrincipal(
                user.getId(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getRole(),
                Boolean.TRUE.equals(user.getIsActive()));
        String token = jwtService.generateToken(principal);
        return AuthTokenVO.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresInMs(appProperties.getJwt().getExpirationMs())
                .user(userMapper.toProfileVO(user))
                .build();
    }
}
