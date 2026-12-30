package com.eventhub.auth.service.impl;

import com.eventhub.auth.dto.ForgotPasswordDTO;
import com.eventhub.auth.dto.LoginDTO;
import com.eventhub.auth.dto.RegisterDTO;
import com.eventhub.auth.dto.ResetPasswordDTO;
import com.eventhub.auth.entity.PasswordResetToken;
import com.eventhub.auth.repo.PasswordResetTokenRepository;
import com.eventhub.auth.service.AuthService;
import com.eventhub.auth.service.TokenIssuer;
import com.eventhub.auth.vo.AuthTokenVO;
import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.exception.FieldValidationException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.util.HashUtils;
import com.eventhub.common.validation.ValidationRules;
import com.eventhub.notification.NotificationService;
import com.eventhub.user.entity.User;
import com.eventhub.user.entity.UserRole;
import com.eventhub.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final int RESET_TOKEN_MINUTES = 60;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenIssuer tokenIssuer;
    private final NotificationService notificationService;
    private final Clock appClock;

    @Override
    @Transactional
    public AuthTokenVO register(RegisterDTO dto) {
        assertConfirmed(dto.getPassword(), dto.getConfirmPassword());
        String email = normalizeEmail(dto.getEmail());
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(MsgCode.MSG_02);
        }
        User user = new User();
        user.setFullName(dto.getFullName());
        user.setEmail(email);
        user.setPhone(dto.getPhone());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setRole(UserRole.ATTENDEE);
        user.setReputationPoint(0);
        user.setIsActive(true);
        User saved = userRepository.save(user);
        saved.setCreatedBy(saved.getId());
        saved.setUpdatedBy(saved.getId());
        return tokenIssuer.issue(userRepository.save(saved));
    }

    /** UC-02: kiểm tra mật khẩu trước, chỉ báo "bị khóa" cho người nhập đúng mật khẩu. */
    @Override
    @Transactional(readOnly = true)
    public AuthTokenVO login(LoginDTO dto) {
        User user = userRepository.findByEmail(normalizeEmail(dto.getEmail())).orElse(null);
        if (user == null) {
            // Tốn thời gian băm như trường hợp có tài khoản để không lộ email tồn tại qua thời gian phản hồi.
            passwordEncoder.encode(dto.getPassword().substring(0, Math.min(8, dto.getPassword().length())));
            throw new BusinessException(MsgCode.MSG_03);
        }
        if (!passwordEncoder.matches(dto.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(MsgCode.MSG_03);
        }
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new BusinessException(MsgCode.MSG_04);
        }
        return tokenIssuer.issue(user);
    }

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordDTO dto) {
        userRepository.findByEmail(normalizeEmail(dto.getEmail()))
                .filter(user -> Boolean.TRUE.equals(user.getIsActive()))
                .ifPresent(user -> {
                    Instant now = Instant.now(appClock);
                    String rawToken = HashUtils.randomTokenHex(32);
                    PasswordResetToken resetToken = new PasswordResetToken();
                    resetToken.setUser(user);
                    resetToken.setTokenHash(HashUtils.sha256Hex(rawToken));
                    resetToken.setExpiresAt(now.plus(RESET_TOKEN_MINUTES, ChronoUnit.MINUTES));
                    passwordResetTokenRepository.save(resetToken);
                    notificationService.passwordReset(user, rawToken);
                });
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordDTO dto) {
        assertConfirmed(dto.getNewPassword(), dto.getConfirmPassword());
        Instant now = Instant.now(appClock);
        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByTokenHashForUpdate(HashUtils.sha256Hex(dto.getToken().trim()))
                .filter(t -> t.getUsedAt() == null && now.isBefore(t.getExpiresAt()))
                .orElseThrow(() -> new BusinessException(MsgCode.RESET_TOKEN_INVALID));
        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
        user.setUpdatedBy(user.getId());
        userRepository.save(user);
        // Các link khác còn hạn của người này cũng hết hiệu lực cùng lúc.
        passwordResetTokenRepository.markAllUsed(user.getId(), now);
    }

    private static void assertConfirmed(String password, String confirm) {
        if (confirm != null && !confirm.equals(password)) {
            throw new FieldValidationException("confirmPassword", ValidationRules.PASSWORD_CONFIRM_MESSAGE);
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
