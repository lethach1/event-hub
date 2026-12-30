package com.eventhub.notification;

/** Cổng gửi email thật sự. Ném exception khi gửi lỗi. */
public interface EmailGateway {

    void send(EmailMessage message) throws Exception;

    /** false: chỉ ghi ra log, không tới người nhận. */
    default boolean delivers() {
        return true;
    }
}
