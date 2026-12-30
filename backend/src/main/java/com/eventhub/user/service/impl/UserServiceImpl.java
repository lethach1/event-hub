package com.eventhub.user.service.impl;

import com.eventhub.auth.service.TokenIssuer;
import com.eventhub.auth.vo.AuthTokenVO;
import com.eventhub.common.exception.FieldValidationException;
import com.eventhub.common.validation.ValidationRules;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.security.SecurityUtils;
import com.eventhub.user.dto.ChangePasswordDTO;
import com.eventhub.user.dto.UpdateProfileDTO;
import com.eventhub.user.entity.User;
import com.eventhub.user.mapper.UserMapper;
import com.eventhub.user.repo.UserRepository;
import com.eventhub.user.service.UserService;
import com.eventhub.user.vo.UserProfileVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenIssuer tokenIssuer;

    @Override
    public UserProfileVO getCurrentProfile() {
        return userMapper.toProfileVO(requireCurrentUser());
    }

    @Override
    @Transactional
    public UserProfileVO updateCurrentProfile(UpdateProfileDTO dto) {
        User user = requireCurrentUser();
        user.setFullName(dto.getFullName());
        user.setPhone(dto.getPhone());
        return userMapper.toProfileVO(userRepository.save(user));
    }

    @Override
    @Transactional
    public AuthTokenVO changePassword(ChangePasswordDTO dto) {
        User user = requireCurrentUser();
        if (!passwordEncoder.matches(dto.getCurrentPassword(), user.getPasswordHash())) {
            throw new FieldValidationException("currentPassword", "Mật khẩu hiện tại không đúng");
        }
        if (dto.getConfirmPassword() != null && !dto.getConfirmPassword().equals(dto.getNewPassword())) {
            throw new FieldValidationException("confirmPassword", ValidationRules.PASSWORD_CONFIRM_MESSAGE);
        }
        user.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
        // Đổi mật khẩu làm mọi token cũ hết hiệu lực; cấp token mới cho phiên đang dùng.
        return tokenIssuer.issue(userRepository.save(user));
    }

    private User requireCurrentUser() {
        Long userId = SecurityUtils.requireCurrentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(MsgCode.USER_NOT_FOUND));
    }
}
