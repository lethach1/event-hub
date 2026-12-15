package com.eventhub.user.service.impl;

import com.eventhub.common.exception.BusinessException;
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

    @Override
    public UserProfileVO getCurrentProfile() {
        return userMapper.toProfileVO(requireCurrentUser());
    }

    @Override
    @Transactional
    public UserProfileVO updateCurrentProfile(UpdateProfileDTO dto) {
        User user = requireCurrentUser();
        user.setFullName(dto.getFullName().trim());
        user.setPhone(dto.getPhone().trim());
        return userMapper.toProfileVO(userRepository.save(user));
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordDTO dto) {
        User user = requireCurrentUser();
        if (!passwordEncoder.matches(dto.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessException(MsgCode.MSG_38);
        }
        user.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
        userRepository.save(user);
    }

    private User requireCurrentUser() {
        Long userId = SecurityUtils.requireCurrentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_40));
    }
}
