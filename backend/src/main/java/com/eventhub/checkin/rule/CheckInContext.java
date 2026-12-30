package com.eventhub.checkin.rule;

import com.eventhub.event.entity.Event;
import com.eventhub.registration.entity.Registration;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CheckInContext {

    /** Sự kiện nhân viên đang trực. */
    private final Event event;
    /** null khi không tìm thấy mã. */
    private final Registration registration;
    private final Instant now;
}
