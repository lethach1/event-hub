package com.eventhub.user.service;

import com.eventhub.user.dto.ChangePasswordDTO;
import com.eventhub.user.dto.UpdateProfileDTO;
import com.eventhub.user.vo.UserProfileVO;

public interface UserService {

    UserProfileVO getCurrentProfile();

    UserProfileVO updateCurrentProfile(UpdateProfileDTO dto);

    void changePassword(ChangePasswordDTO dto);
}
