package com.eventhub.notification.repo;

import com.eventhub.notification.entity.EmailLog;
import com.eventhub.notification.entity.EmailSendStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {

    boolean existsByEmailTypeAndRegistrationIdAndReminderMarkAndSendStatusNot(
            String emailType, Long registrationId, String reminderMark, EmailSendStatus sendStatus);

    Optional<EmailLog> findByEmailTypeAndRegistrationIdAndReminderMark(
            String emailType, Long registrationId, String reminderMark);
}
