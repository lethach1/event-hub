package com.eventhub.event.service;

import com.eventhub.common.api.FieldErrorItem;
import com.eventhub.common.exception.FieldValidationException;
import com.eventhub.common.validation.ValidationRules;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventFormat;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Các ràng buộc liên quan nhiều trường của sự kiện (SRS mục 12, 13). Dùng chung khi tạo, sửa và đăng. */
@Component
public class EventValidator {

    public void validate(Event event) {
        List<FieldErrorItem> errors = new ArrayList<>();
        if (event.getTitle() == null || event.getTitle().length() < 5) {
            errors.add(new FieldErrorItem("title", ValidationRules.TITLE_MESSAGE));
        }
        if (event.getCategory() == null) {
            errors.add(new FieldErrorItem("categoryId", "Chọn danh mục"));
        }
        if (event.getCapacity() == null || event.getCapacity() < 1) {
            errors.add(new FieldErrorItem("capacity", "Sức chứa phải lớn hơn 0"));
        }
        if (event.getStartAt() == null) {
            errors.add(new FieldErrorItem("startAt", "Chọn giờ bắt đầu"));
        }
        if (event.getEndAt() == null) {
            errors.add(new FieldErrorItem("endAt", "Chọn giờ kết thúc"));
        }
        if (event.getStartAt() != null && event.getEndAt() != null && !event.getEndAt().isAfter(event.getStartAt())) {
            errors.add(new FieldErrorItem("endAt", "Giờ kết thúc phải sau giờ bắt đầu"));
        }
        if (event.getRegisterCloseAt() != null && event.getStartAt() != null
                && event.getRegisterCloseAt().isAfter(event.getStartAt())) {
            errors.add(new FieldErrorItem("registerCloseAt", "Hạn đăng ký không được sau giờ bắt đầu"));
        }
        if (event.getRegisterOpenAt() != null && event.getRegisterCloseAt() != null
                && !event.getRegisterCloseAt().isAfter(event.getRegisterOpenAt())) {
            errors.add(new FieldErrorItem("registerCloseAt", "Giờ đóng đăng ký phải sau giờ mở đăng ký"));
        }
        if (event.getFormat() == EventFormat.OFFLINE && isBlank(event.getLocation())) {
            errors.add(new FieldErrorItem("location", "Nhập địa điểm cho sự kiện offline"));
        }
        if (event.getFormat() == EventFormat.ONLINE
                && (isBlank(event.getOnlineLink()) || !event.getOnlineLink().matches(ValidationRules.URL_REGEX))) {
            errors.add(new FieldErrorItem("onlineLink", "Nhập link hợp lệ cho sự kiện online"));
        }
        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
