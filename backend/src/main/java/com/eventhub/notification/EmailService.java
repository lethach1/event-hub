package com.eventhub.notification;

public interface EmailService {

    void sendPasswordReset(String recipientEmail, String rawToken);
}
