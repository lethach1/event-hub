package com.eventhub.user.service.impl;

import com.eventhub.common.api.PageResponse;
import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.common.exception.BusinessException;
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
        int size = query.getSize() > 0 ? Math.min(query.getSize(), 100) : 20;
        PageRequest pageable = PageRequest.of(Math.max(query.getPage(), 0), size, Sort.by("id").ascending());
        Page<User> page = query.getRole() == null
                ? userRepository.findAll(pageable)
                : userRepository.findByRole(query.getRole(), pageable);
        return PageResponse.of(
                page.getContent().stream().map(userMapper::toProfileVO).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Override
    @Transactional
    public UserProfileVO create(AdminUserCreateDTO dto) {
        String email = dto.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(MsgCode.MSG_03);
        }
        if (dto.getRole() == UserRole.ADMIN) {
            // allow creating admin for demo
        }
        User user = new User();
        user.setFullName(dto.getFullName().trim());
        user.setEmail(email);
        user.setPhone(dto.getPhone().trim());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setRole(dto.getRole());
        user.setReputationPoint(0);
        user.setIsActive(true);
        User saved = userRepository.save(user);
        saved.setCreatedBy(saved.getId());
        saved.setUpdatedBy(saved.getId());
        saved = userRepository.save(saved);
        UserProfileVO vo = userMapper.toProfileVO(saved);
        auditService.record(AuditAction.CREATE_USER, "USER", saved.getId(), null, vo);
        return vo;
    }

    @Override
    @Transactional
    public UserProfileVO setActive(Long id, ActiveStatusDTO dto) {
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException(MsgCode.MSG_40));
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
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException(MsgCode.MSG_40));
        UserProfileVO before = userMapper.toProfileVO(user);
        user.setBlockedUntil(null);
        User saved = userRepository.save(user);
        UserProfileVO after = userMapper.toProfileVO(saved);
        auditService.record(AuditAction.UNBLOCK_REGISTRATION, "USER", id, before, after);
        return after;
    }
}
