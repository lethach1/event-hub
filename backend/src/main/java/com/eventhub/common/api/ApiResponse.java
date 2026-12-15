package com.eventhub.common.api;

import com.eventhub.common.msg.MsgCode;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;
    private String code;
    private String message;
    private T data;

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, null, null, data);
    }

    public static ApiResponse<Void> ok() {
        return new ApiResponse<>(true, null, null, null);
    }

    public static <T> ApiResponse<T> fail(MsgCode msgCode) {
        return new ApiResponse<>(false, msgCode.getCode(), msgCode.getMessage(), null);
    }

    public static <T> ApiResponse<T> fail(String code, String message) {
        return new ApiResponse<>(false, code, message, null);
    }

    public static ApiResponse<Map<String, List<FieldErrorItem>>> failValidation(List<FieldErrorItem> errors) {
        return new ApiResponse<>(false, "VALIDATION", "Dữ liệu không hợp lệ", Map.of("errors", errors));
    }
}
