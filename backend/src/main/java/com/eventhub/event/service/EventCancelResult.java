package com.eventhub.event.service;

import com.eventhub.event.vo.EventDetailVO;

public record EventCancelResult(EventDetailVO event, long refundPendingTickets) {
}
