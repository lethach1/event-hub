package com.eventhub.common.exception;

import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.api.FieldErrorItem;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.validation.ValidationRules;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Object>> handleBusiness(BusinessException ex) {
        MsgCode code = ex.getMsgCode();
        return ResponseEntity.status(code.getHttpStatus()).body(ApiResponse.fail(code.getCode(), ex.getMessage(), ex.getData()));
    }

    @ExceptionHandler(FieldValidationException.class)
    public ResponseEntity<ApiResponse<?>> handleFieldValidation(FieldValidationException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.failValidation(ex.getErrors()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<?>> handleValidation(MethodArgumentNotValidException ex) {
        List<FieldErrorItem> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldError)
                .toList();
        return ResponseEntity.badRequest().body(ApiResponse.failValidation(errors));
    }

    @ExceptionHandler({MaxUploadSizeExceededException.class})
    public ResponseEntity<ApiResponse<?>> handleUploadTooLarge(MaxUploadSizeExceededException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.failValidation(
                List.of(new FieldErrorItem("file", ValidationRules.COVER_MESSAGE))));
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            ServletRequestBindingException.class,
            MissingServletRequestPartException.class,
            MultipartException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(Exception ex) {
        log.debug("Bad request: {}", ex.getMessage());
        return fail(MsgCode.BAD_REQUEST);
    }

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<ApiResponse<Void>> handleUnknownUrl(Exception ex) {
        return fail(MsgCode.NOT_FOUND);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethod(HttpRequestMethodNotSupportedException ex) {
        return fail(MsgCode.METHOD_NOT_ALLOWED);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMediaType(HttpMediaTypeNotSupportedException ex) {
        return fail(MsgCode.UNSUPPORTED_MEDIA_TYPE);
    }

    /** Ràng buộc duy nhất / khóa bản ghi ở DB là chốt chặn cuối khi có thao tác đồng thời. */
    @ExceptionHandler({DataIntegrityViolationException.class, PessimisticLockingFailureException.class})
    public ResponseEntity<ApiResponse<Void>> handleConflict(Exception ex) {
        if (String.valueOf(ex.getMessage()).contains("uk_users_email")) {
            return fail(MsgCode.MSG_02);
        }
        log.warn("Data conflict: {}", ex.getMessage());
        return fail(MsgCode.CONFLICT);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        return fail(MsgCode.MSG_01);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuth(AuthenticationException ex) {
        return fail(MsgCode.UNAUTHENTICATED);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex) {
        log.error("Unhandled error", ex);
        return fail(MsgCode.INTERNAL);
    }

    private static ResponseEntity<ApiResponse<Void>> fail(MsgCode code) {
        return ResponseEntity.status(code.getHttpStatus()).body(ApiResponse.fail(code));
    }

    private FieldErrorItem toFieldError(FieldError error) {
        String message = error.isBindingFailure() ? "Giá trị không hợp lệ" : error.getDefaultMessage();
        return new FieldErrorItem(error.getField(), message);
    }
}
