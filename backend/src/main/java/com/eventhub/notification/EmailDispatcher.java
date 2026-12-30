package com.eventhub.notification;

import com.eventhub.config.AsyncConfig;
import com.eventhub.notification.entity.EmailLog;
import com.eventhub.notification.entity.EmailSendStatus;
import com.eventhub.notification.repo.EmailLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Gửi email sau khi giao dịch nghiệp vụ đã commit, ở luồng nền: email lỗi không ảnh hưởng nghiệp vụ (UC-24).
 * Mỗi email ghi một dòng email_logs; gửi lại email từng lỗi thì cập nhật chính dòng đó.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailDispatcher {

    private final EmailGateway emailGateway;
    private final EmailLogRepository emailLogRepository;

    @Async(AsyncConfig.MAIL_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onEmail(EmailMessage message) {
        dispatch(message);
    }

    /** @return true nếu gửi thành công. Không bao giờ ném exception. */
    public boolean dispatch(EmailMessage message) {
        String error = null;
        try {
            emailGateway.send(message);
        } catch (Exception ex) {
            log.warn("Gửi email {} cho lượt đăng ký {} thất bại: {}",
                    message.type(), message.registrationId(), ex.toString());
            error = ex.toString();
        }
        try {
            saveLog(message, error);
        } catch (RuntimeException ex) {
            log.error("Không ghi được email_logs cho {} / {}", message.type(), message.registrationId(), ex);
        }
        return error == null;
    }

    private void saveLog(EmailMessage message, String error) {
        EmailLog entry = message.registrationId() == null ? new EmailLog()
                : emailLogRepository.findByEmailTypeAndRegistrationIdAndReminderMark(
                        message.type(), message.registrationId(), message.mark()).orElseGet(EmailLog::new);
        entry.setEmailType(message.type());
        entry.setRecipient(message.recipient());
        entry.setRegistrationId(message.registrationId());
        entry.setEventId(message.eventId());
        entry.setReminderMark(message.mark());
        entry.setSendStatus(error != null ? EmailSendStatus.FAILED
                : emailGateway.delivers() ? EmailSendStatus.SENT : EmailSendStatus.SKIPPED);
        entry.setErrorMessage(error == null ? null : error.substring(0, Math.min(500, error.length())));
        emailLogRepository.save(entry);
    }
}
