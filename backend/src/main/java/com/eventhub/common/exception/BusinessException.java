package com.eventhub.common.exception;

import com.eventhub.common.msg.MsgCode;
import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

    private final MsgCode msgCode;
    /** Dữ liệu trả kèm lỗi, null nếu không có. */
    private final transient Object data;

    public BusinessException(MsgCode msgCode, Object... args) {
        this(null, msgCode, args);
    }

    private BusinessException(Object data, MsgCode msgCode, Object... args) {
        super(msgCode.format(args));
        this.msgCode = msgCode;
        this.data = data;
    }

    public static BusinessException withData(Object data, MsgCode msgCode, Object... args) {
        return new BusinessException(data, msgCode, args);
    }
}
