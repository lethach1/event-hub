package com.eventhub.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Dev/demo: ghi nội dung email ra log thay vì gửi. Dùng profile {@code mail} để gửi qua SMTP. */
@Slf4j
@Component
@Profile("!mail")
public class ConsoleEmailGateway implements EmailGateway {

    @Override
    public void send(EmailMessage message) {
        log.info("[DEV-EMAIL] {} → {} | {}\n{}", message.type(), message.recipient(), message.subject(), message.text());
    }

    @Override
    public boolean delivers() {
        return false;
    }
}
