package com.eventhub.it;

import com.eventhub.notification.EmailGateway;
import com.eventhub.notification.EmailMessage;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Thay cổng gửi ra ngoài; phần dựng nội dung, gửi sau commit và ghi email_logs vẫn là code thật. */
public class RecordingEmailGateway implements EmailGateway {

    private final List<EmailMessage> sent = new CopyOnWriteArrayList<>();
    private volatile boolean failing;

    @Override
    public void send(EmailMessage message) {
        if (failing) {
            throw new IllegalStateException("SMTP không phản hồi");
        }
        sent.add(message);
    }

    public void reset() {
        sent.clear();
        failing = false;
    }

    public void setFailing(boolean failing) {
        this.failing = failing;
    }

    public List<EmailMessage> ofType(String type) {
        return sent.stream().filter(m -> m.type().equals(type)).toList();
    }
}
