package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.util.TimeUtils;
import com.eventhub.registration.entity.Registration;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Bước 5–7 của UC-16. SRS không nêu WAITLISTED và NO_SHOW nên hai trạng thái này trả mã riêng. */
@Component
@Order(4)
public class TicketStatusRule implements CheckInRule {

    @Override
    public Optional<CheckInFailure> evaluate(CheckInContext context) {
        Registration registration = context.getRegistration();
        return switch (registration.getStatus()) {
            case CONFIRMED -> Optional.empty();
            case PENDING_PAYMENT -> Optional.of(new CheckInFailure(MsgCode.MSG_34));
            case CANCELLED, REFUNDED, REFUND_PENDING, EXPIRED -> Optional.of(new CheckInFailure(MsgCode.MSG_35));
            case CHECKED_IN -> Optional.of(new CheckInFailure(MsgCode.MSG_36,
                    TimeUtils.hourMinute(registration.getCheckedInAt(), context.getNow())));
            case WAITLISTED -> Optional.of(new CheckInFailure(MsgCode.TICKET_NOT_VALID, "đang trong danh sách chờ"));
            case NO_SHOW -> Optional.of(new CheckInFailure(MsgCode.TICKET_NOT_VALID, "đã ghi nhận vắng mặt"));
        };
    }
}
