package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.util.TimeUtils;
import com.eventhub.event.entity.Event;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/** BR-14: từ (giờ bắt đầu − số phút mở check-in) đến giờ kết thúc. */
@Component
@Order(3)
public class CheckInWindowRule implements CheckInRule {

    @Override
    public Optional<CheckInFailure> evaluate(CheckInContext context) {
        Event event = context.getEvent();
        Instant now = context.getNow();
        Instant open = event.getStartAt().minus(event.getCheckinOpenMinutes(), ChronoUnit.MINUTES);
        if (now.isBefore(open)) {
            return Optional.of(new CheckInFailure(MsgCode.MSG_32, TimeUtils.hourMinute(open, now)));
        }
        if (now.isAfter(event.getEndAt())) {
            return Optional.of(new CheckInFailure(MsgCode.MSG_33));
        }
        return Optional.empty();
    }
}
