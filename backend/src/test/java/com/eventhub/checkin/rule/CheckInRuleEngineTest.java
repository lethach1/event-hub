package com.eventhub.checkin.rule;

import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CheckInRuleEngineTest {

    @Test
    void failsWhenQrMissing() {
        CheckInRuleEngine engine = new CheckInRuleEngine(List.of(
                new QrOrCodeExistsRule(),
                new EventAllowsCheckInRule()));
        Event event = new Event();
        event.setStatus(EventStatus.ONGOING);
        CheckInContext ctx = CheckInContext.builder()
                .eventId(1L)
                .event(event)
                .registration(null)
                .now(Instant.now())
                .build();
        BusinessException ex = assertThrows(BusinessException.class, () -> engine.evaluate(ctx));
        assertEquals(MsgCode.MSG_36, ex.getMsgCode());
    }

    @Test
    void failsWhenAlreadyCheckedIn() {
        CheckInRuleEngine engine = new CheckInRuleEngine(List.of(new AlreadyCheckedInRule()));
        Registration reg = new Registration();
        reg.setStatus(RegistrationStatus.CHECKED_IN);
        CheckInContext ctx = CheckInContext.builder()
                .registration(reg)
                .now(Instant.now())
                .build();
        BusinessException ex = assertThrows(BusinessException.class, () -> engine.evaluate(ctx));
        assertEquals(MsgCode.MSG_31, ex.getMsgCode());
    }

    @Test
    void failsOutsideWindow() {
        CheckInRuleEngine engine = new CheckInRuleEngine(List.of(new CheckInWindowRule()));
        Event event = new Event();
        event.setCheckinOpenMinutes(60);
        event.setStartAt(Instant.now().plus(2, ChronoUnit.DAYS));
        event.setEndAt(Instant.now().plus(3, ChronoUnit.DAYS));
        CheckInContext ctx = CheckInContext.builder()
                .event(event)
                .now(Instant.now())
                .build();
        BusinessException ex = assertThrows(BusinessException.class, () -> engine.evaluate(ctx));
        assertEquals(MsgCode.MSG_34, ex.getMsgCode());
    }
}
