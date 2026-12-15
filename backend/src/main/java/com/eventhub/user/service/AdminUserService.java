package com.eventhub.user.service;

import com.eventhub.common.api.PageResponse;
import com.eventhub.user.dto.ActiveStatusDTO;
import com.eventhub.user.dto.AdminUserCreateDTO;
import com.eventhub.user.dto.AdminUserQueryDTO;
import com.eventhub.user.vo.UserProfileVO;

public interface AdminUserService {

    PageResponse<UserProfileVO> list(AdminUserQueryDTO query);

    UserProfileVO create(AdminUserCreateDTO dto);

    UserProfileVO setActive(Long id, ActiveStatusDTO dto);

    UserProfileVO unblockRegistration(Long id);
}
