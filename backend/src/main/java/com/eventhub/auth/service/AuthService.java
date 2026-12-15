package com.eventhub.auth.service;

import com.eventhub.auth.dto.ForgotPasswordDTO;
import com.eventhub.auth.dto.LoginDTO;
import com.eventhub.auth.dto.RegisterDTO;
import com.eventhub.auth.dto.ResetPasswordDTO;
import com.eventhub.auth.vo.AuthTokenVO;

public interface AuthService {

    AuthTokenVO register(RegisterDTO dto);

    AuthTokenVO login(LoginDTO dto);

    void forgotPassword(ForgotPasswordDTO dto);

    void resetPassword(ResetPasswordDTO dto);
}
