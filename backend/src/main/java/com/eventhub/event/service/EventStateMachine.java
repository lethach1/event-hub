package com.eventhub.event.service;

import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.event.entity.EventStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class EventStateMachine {

    private final Map<EventStatus, Set<EventStatus>> transitions = new EnumMap<>(EventStatus.class);

    public EventStateMachine() {
        transitions.put(EventStatus.DRAFT, EnumSet.of(EventStatus.PUBLISHED, EventStatus.CANCELLED));
        transitions.put(EventStatus.PUBLISHED, EnumSet.of(
                EventStatus.HIDDEN, EventStatus.ONGOING, EventStatus.CANCELLED));
        // Đang ẩn thì kết thúc thẳng, không qua ONGOING vì ONGOING hiện công khai
        transitions.put(EventStatus.HIDDEN, EnumSet.of(
                EventStatus.PUBLISHED, EventStatus.COMPLETED, EventStatus.CANCELLED));
        transitions.put(EventStatus.ONGOING, EnumSet.of(EventStatus.COMPLETED));
        transitions.put(EventStatus.COMPLETED, EnumSet.noneOf(EventStatus.class));
        transitions.put(EventStatus.CANCELLED, EnumSet.noneOf(EventStatus.class));
    }

    public void assertTransition(EventStatus from, EventStatus to) {
        Set<EventStatus> allowed = transitions.getOrDefault(from, EnumSet.noneOf(EventStatus.class));
        if (!allowed.contains(to)) {
            throw new BusinessException(MsgCode.EVENT_INVALID_STATE);
        }
    }
}
