package com.eventhub.event.dto;

import com.eventhub.common.validation.ValidationRules;
import com.eventhub.event.entity.EventFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class EventCreateDTO {

    @NotBlank(message = ValidationRules.TITLE_MESSAGE)
    @Size(min = 5, max = 200, message = ValidationRules.TITLE_MESSAGE)
    private String title;

    private String description;

    @NotNull(message = "Chọn danh mục")
    private Long categoryId;

    @NotNull(message = "Chọn hình thức")
    private EventFormat format = EventFormat.OFFLINE;

    @Size(max = 255, message = "Địa điểm tối đa 255 ký tự")
    private String location;

    @Size(max = 255, message = "Link tối đa 255 ký tự")
    private String onlineLink;

    @NotNull(message = "Chọn giờ bắt đầu")
    private Instant startAt;

    @NotNull(message = "Chọn giờ kết thúc")
    private Instant endAt;

    private Instant registerOpenAt;
    private Instant registerCloseAt;

    @NotNull(message = "Nhập giá vé")
    @Min(value = 0, message = "Giá vé không được âm")
    private Long ticketPrice = 0L;

    @NotNull(message = "Nhập sức chứa")
    @Min(value = 1, message = "Sức chứa phải lớn hơn 0")
    private Integer capacity;

    @Min(value = 1, message = ValidationRules.HOURS_HOLD_MESSAGE)
    @Max(value = 168, message = ValidationRules.HOURS_HOLD_MESSAGE)
    private Integer holdHours;

    private Boolean waitlistEnabled;
    private Boolean reminderEnabled;

    @Min(value = 1, message = ValidationRules.HOURS_REMIND_MESSAGE)
    @Max(value = 168, message = ValidationRules.HOURS_REMIND_MESSAGE)
    private Integer reminderHours1;

    @Min(value = 1, message = ValidationRules.HOURS_REMIND_MESSAGE)
    @Max(value = 168, message = ValidationRules.HOURS_REMIND_MESSAGE)
    private Integer reminderHours2;

    private Boolean selfCancelEnabled;

    @Min(value = 0, message = "Hạn chót tự hủy không được âm")
    private Integer selfCancelBeforeHours;

    @Min(value = 0, message = "Số phút mở check-in không được âm")
    private Integer checkinOpenMinutes;

    private Boolean feedbackEnabled;

    /** Để trống: bật khi sự kiện miễn phí, tắt khi có phí (BRD mục 6). */
    private Boolean noshowPenaltyEnabled;

    public void setTitle(String title) {
        this.title = ValidationRules.trim(title);
    }
}
