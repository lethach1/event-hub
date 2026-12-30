package com.eventhub.common.exception;

import com.eventhub.common.api.FieldErrorItem;
import lombok.Getter;

import java.util.List;

/**
 * Lỗi dữ liệu nhập phát hiện ở tầng service; trả về cùng định dạng với lỗi bean validation
 * để giao diện hiện ngay dưới ô nhập (SRS mục 13).
 */
@Getter
public class FieldValidationException extends RuntimeException {

    private final List<FieldErrorItem> errors;

    public FieldValidationException(List<FieldErrorItem> errors) {
        super(errors.isEmpty() ? "Dữ liệu không hợp lệ" : errors.get(0).getMessage());
        this.errors = List.copyOf(errors);
    }

    public FieldValidationException(String field, String message) {
        this(List.of(new FieldErrorItem(field, message)));
    }
}
