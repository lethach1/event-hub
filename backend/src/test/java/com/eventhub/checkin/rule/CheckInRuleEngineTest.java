package com.eventhub.checkin.rule;

import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.event.entity.Event;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Mã thông báo theo UC-16 và mục 13 của SRS. */
class CheckInRuleEngineTest {

    private static final Instant NOW = Instant.parse("2026-12-15T03:00:00Z");

    private final CheckInRuleEngine engine = new CheckInRuleEngine(List.of(
            new QrOrCodeExistsRule(), new RegistrationBelongsToEventRule(),
            new CheckInWindowRule(), new TicketStatusRule()));

    private static Event event(long id, Instant start) {
        Event event = new Event();
        event.setId(id);
        event.setTitle("Sự kiện " + id);
        event.setCheckinOpenMinutes(60);
        event.setStartAt(start);
        event.setEndAt(start.plus(2, ChronoUnit.HOURS));
        return event;
    }

    private static Registration ticket(Event event, RegistrationStatus status) {
        Registration registration = new Registration();
        User user = new User();
        user.setFullName("Khách mời");
        registration.setUser(user);
        registration.setEvent(event);
        registration.setStatus(status);
        registration.setCheckedInAt(NOW);
        return registration;
    }

    private MsgCode failure(Event event, Registration registration) {
        return assertThrows(BusinessException.class, () -> engine.evaluate(CheckInContext.builder()
                .event(event).registration(registration).now(NOW).build())).getMsgCode();
    }

    @Test
    void unknownCode() {
        assertEquals(MsgCode.MSG_30, failure(event(1, NOW), null));
    }

    @Test
    void wrongEventIsReportedBeforeTimeAndStatus() {
        Event scanning = event(1, NOW.plus(2, ChronoUnit.DAYS));
        assertEquals(MsgCode.MSG_31, failure(scanning, ticket(event(2, NOW), RegistrationStatus.CANCELLED)));
    }

    @Test
    void windowBoundaries() {
        Event opensNow = event(1, NOW.plus(60, ChronoUnit.MINUTES));
        assertDoesNotThrow(() -> engine.evaluate(CheckInContext.builder().event(opensNow)
                .registration(ticket(opensNow, RegistrationStatus.CONFIRMED)).now(NOW).build()));
        Event tooEarly = event(1, NOW.plus(60, ChronoUnit.MINUTES).plusMillis(1));
        assertEquals(MsgCode.MSG_32, failure(tooEarly, ticket(tooEarly, RegistrationStatus.CONFIRMED)));
        Event ended = event(1, NOW.minus(2, ChronoUnit.HOURS).minusMillis(1));
        assertEquals(MsgCode.MSG_33, failure(ended, ticket(ended, RegistrationStatus.CONFIRMED)));
    }

    @ParameterizedTest
    @CsvSource({"PENDING_PAYMENT,MSG_34", "CANCELLED,MSG_35", "EXPIRED,MSG_35", "REFUND_PENDING,MSG_35",
            "REFUNDED,MSG_35", "CHECKED_IN,MSG_36", "WAITLISTED,TICKET_NOT_VALID", "NO_SHOW,TICKET_NOT_VALID"})
    void ticketStatus(RegistrationStatus status, MsgCode expected) {
        Event event = event(1, NOW);
        assertEquals(expected, failure(event, ticket(event, status)));
    }
}
