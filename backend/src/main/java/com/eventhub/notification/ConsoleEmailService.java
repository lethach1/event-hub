package com.eventhub.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * Dev/demo: log email body thay vì SMTP thật (PLAN-BE §2 #5, §11).
 * Active khi không có profile {@code mail}.
 */
@Slf4j
@Service
@Profile("!mail")
public class ConsoleEmailService implements EmailService {

    @Override
    public void sendPasswordReset(String recipientEmail, String rawToken) {
        log.info("[DEV-EMAIL] EM-forgot → {} | reset token (dùng 1 lần, 60 phút): {}", recipientEmail, rawToken);
    }
}
