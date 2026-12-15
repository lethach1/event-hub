package com.eventhub.registration.event;

import com.eventhub.notification.EmailService;
import com.eventhub.registration.entity.RegistrationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class RegistrationEmailListener {

    private final EmailService emailService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCreated(RegistrationCreatedEvent event) {
        if (event.status() == RegistrationStatus.WAITLISTED) {
            emailService.sendRegistrationWaitlisted(event.recipientEmail(), event.registrationCode(), event.eventTitle());
        } else if (event.status() == RegistrationStatus.PENDING_PAYMENT) {
            emailService.sendRegistrationPendingPayment(event.recipientEmail(), event.registrationCode(), event.eventTitle());
        } else if (event.status() == RegistrationStatus.CONFIRMED) {
            emailService.sendRegistrationConfirmed(event.recipientEmail(), event.registrationCode(), event.eventTitle());
        }
    }
}
