package com.eventhub.notification;

public interface EmailService {

    void sendPasswordReset(String recipientEmail, String rawToken);

    void sendRegistrationConfirmed(String recipientEmail, String registrationCode, String eventTitle);

    void sendRegistrationPendingPayment(String recipientEmail, String registrationCode, String eventTitle);

    void sendRegistrationWaitlisted(String recipientEmail, String registrationCode, String eventTitle);

    void sendRegistrationCancelled(String recipientEmail, String registrationCode, String eventTitle);
}
