package com.eventhub.notification.repo;

import com.eventhub.notification.entity.EmailLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {

    boolean existsByEmailTypeAndRegistrationIdAndReminderMark(
            String emailType, Long registrationId, String reminderMark);
}
