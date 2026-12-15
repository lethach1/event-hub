package com.eventhub.common.exception;

import com.eventhub.common.msg.MsgCode;
import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

    private final MsgCode msgCode;

    public BusinessException(MsgCode msgCode) {
        super(msgCode.getMessage());
        this.msgCode = msgCode;
    }
}
