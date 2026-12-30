package com.eventhub.common.exception;

import com.eventhub.common.msg.MsgCode;

public class NotFoundException extends BusinessException {

    public NotFoundException(MsgCode msgCode) {
        super(msgCode);
    }
}
