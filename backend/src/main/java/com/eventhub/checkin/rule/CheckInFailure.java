package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;

public record CheckInFailure(MsgCode code, Object... args) {
}
