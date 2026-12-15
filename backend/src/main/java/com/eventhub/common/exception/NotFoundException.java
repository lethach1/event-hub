package com.eventhub.common.exception;

import com.eventhub.common.msg.MsgCode;
import lombok.Getter;

@Getter
public class NotFoundException extends RuntimeException {

    private final MsgCode msgCode;

    public NotFoundException(MsgCode msgCode) {
        super(msgCode.getMessage());
        this.msgCode = msgCode;
    }

    public NotFoundException() {
        this(MsgCode.MSG_06);
    }
}
