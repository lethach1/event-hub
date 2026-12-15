package com.eventhub.registration.service;

import com.eventhub.common.api.PageResponse;
import com.eventhub.registration.dto.CancelRegistrationDTO;
import com.eventhub.registration.dto.MyRegistrationQueryDTO;
import com.eventhub.registration.vo.RegistrationDetailVO;
import com.eventhub.registration.vo.RegistrationListVO;

public interface RegistrationService {

    RegistrationDetailVO register(Long eventId);

    PageResponse<RegistrationListVO> myRegistrations(MyRegistrationQueryDTO query);

    RegistrationDetailVO myRegistrationDetail(String code);

    RegistrationDetailVO cancel(String code, CancelRegistrationDTO dto);

    RegistrationDetailVO leaveWaitlist(String code);
}
