package com.eventhub.user.service.impl;

import com.eventhub.common.api.PageResponse;
import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.exception.FieldValidationException;
import com.eventhub.common.security.SecurityUtils;
import com.eventhub.common.util.PageUtils;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.user.dto.ActiveStatusDTO;
import com.eventhub.user.dto.AdminUserCreateDTO;
import com.eventhub.user.dto.AdminUserQueryDTO;
import com.eventhub.user.entity.User;
import com.eventhub.user.entity.UserRole;
import com.eventhub.user.mapper.UserMapper;
import com.eventhub.user.repo.UserRepository;
import com.eventhub.user.service.AdminUserService;
import com.eventhub.user.vo.UserProfileVO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminUserServiceImpl implements AdminUserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Override
    public PageResponse<UserProfileVO> list(AdminUserQueryDTO query) {
        PageRequest pageable = PageUtils.of(query.getPage(), query.getSize(), 20, Sort.by("id").ascending());
        Page<User> page = userRepository.search(
                query.getRole(), query.getIsActive(), PageUtils.containsPattern(query.getQ()), pageable);
        return PageResponse.of(
                page.getContent().stream().map(userMapper::toProfileVO).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Override
    @Transactional
    public UserProfileVO create(AdminUserCreateDTO dto) {
        if (dto.getRole() != UserRole.CASHIER && dto.getRole() != UserRole.CHECKIN) {
            throw new FieldValidationException("role", "Chỉ tạo được tài khoản Thu ngân hoặc Nhân viên check-in");
        }
        String email = dto.getEmail().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(MsgCode.MSG_02);
        }
        User user = new User();
        user.setFullName(dto.getFullName());
        user.setEmail(email);
        user.setPhone(dto.getPhone());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setRole(dto.getRole());
        user.setReputationPoint(0);
        user.setIsActive(true);
        User saved = userRepository.save(user);
        UserProfileVO vo = userMapper.toProfileVO(saved);
        auditService.record(AuditAction.CREATE_USER, "USER", saved.getId(), null, vo);
        return vo;
    }

    @Override
    @Transactional
    public UserProfileVO setActive(Long id, ActiveStatusDTO dto) {
        if (Boolean.FALSE.equals(dto.getIsActive()) && id.equals(SecurityUtils.requireCurrentUserId())) {
            throw new BusinessException(MsgCode.CANNOT_LOCK_SELF);
        }
        User user = userRepository.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException(MsgCode.USER_NOT_FOUND));
        UserProfileVO before = userMapper.toProfileVO(user);
        user.setIsActive(dto.getIsActive());
        User saved = userRepository.save(user);
        UserProfileVO after = userMapper.toProfileVO(saved);
        auditService.record(AuditAction.UPDATE_USER_ACTIVE, "USER", id, before, after);
        return after;
    }

    @Override
    @Transactional
    public UserProfileVO unblockRegistration(Long id) {
        User user = userRepository.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException(MsgCode.USER_NOT_FOUND));
        UserProfileVO before = userMapper.toProfileVO(user);
        user.setBlockedUntil(null);
        User saved = userRepository.save(user);
        UserProfileVO after = userMapper.toProfileVO(saved);
        auditService.record(AuditAction.UNBLOCK_REGISTRATION, "USER", id, before, after);
        return after;
    }
}
