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

    @Override
    public void sendRegistrationConfirmed(String recipientEmail, String registrationCode, String eventTitle) {
        log.info("[DEV-EMAIL] EM-01 Confirmed → {} | code={} | event={}", recipientEmail, registrationCode, eventTitle);
    }

    @Override
    public void sendRegistrationPendingPayment(String recipientEmail, String registrationCode, String eventTitle) {
        log.info("[DEV-EMAIL] EM-02 PendingPayment → {} | code={} | event={}", recipientEmail, registrationCode, eventTitle);
    }

    @Override
    public void sendRegistrationWaitlisted(String recipientEmail, String registrationCode, String eventTitle) {
        log.info("[DEV-EMAIL] EM-04 Waitlisted → {} | code={} | event={}", recipientEmail, registrationCode, eventTitle);
    }

    @Override
    public void sendRegistrationCancelled(String recipientEmail, String registrationCode, String eventTitle) {
        log.info("[DEV-EMAIL] EM-cancel → {} | code={} | event={}", recipientEmail, registrationCode, eventTitle);
    }

    @Override
    public void sendPaymentConfirmed(String recipientEmail, String registrationCode, String eventTitle) {
        log.info("[DEV-EMAIL] EM-03 PaymentConfirmed → {} | code={} | event={}", recipientEmail, registrationCode, eventTitle);
    }

    @Override
    public void sendRefundCompleted(String recipientEmail, String registrationCode, String eventTitle, long refundAmount) {
        log.info("[DEV-EMAIL] EM-10 Refund → {} | code={} | event={} | refund={}",
                recipientEmail, registrationCode, eventTitle, refundAmount);
    }

    @Override
    public void sendEventReminder(String recipientEmail, String registrationCode, String eventTitle, String mark) {
        log.info("[DEV-EMAIL] EM-05 Reminder {} → {} | code={} | event={}",
                mark, recipientEmail, registrationCode, eventTitle);
    }

    @Override
    public void sendNoShowPenalty(String recipientEmail, String registrationCode, String eventTitle, int reputationPoint) {
        log.info("[DEV-EMAIL] EM-11 NoShow → {} | code={} | event={} | reputation={}",
                recipientEmail, registrationCode, eventTitle, reputationPoint);
    }
}
