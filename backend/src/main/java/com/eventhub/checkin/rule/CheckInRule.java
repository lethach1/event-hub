package com.eventhub.checkin.rule;

import com.eventhub.common.msg.MsgCode;

import java.util.Optional;

public interface CheckInRule {

    /**
     * @return empty nếu pass; MsgCode lỗi nếu fail
     */
    Optional<MsgCode> evaluate(CheckInContext context);
}
