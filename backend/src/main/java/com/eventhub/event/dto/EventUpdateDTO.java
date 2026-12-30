package com.eventhub.event.dto;

import com.eventhub.common.validation.ValidationRules;
import com.eventhub.event.entity.EventFormat;
import io.swagger.v3.oas.annotations.Hidden;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/**
 * Trường không gửi lên thì giữ nguyên. Riêng các trường được phép rỗng: gửi {@code null} tường minh nghĩa là
 * xóa giá trị (vd bỏ mốc nhắc thứ hai), xem {@link #isProvided}.
 */
@Getter
@Setter
public class EventUpdateDTO {

    @Size(min = 5, max = 200, message = ValidationRules.TITLE_MESSAGE)
    private String title;

    private String description;
    private Long categoryId;
    private EventFormat format;

    @Size(max = 255, message = "Địa điểm tối đa 255 ký tự")
    private String location;

    @Size(max = 255, message = "Link tối đa 255 ký tự")
    private String onlineLink;

    private Instant startAt;
    private Instant endAt;
    private Instant registerOpenAt;
    private Instant registerCloseAt;

    @Min(value = 0, message = "Giá vé không được âm")
    private Long ticketPrice;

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
    private Boolean noshowPenaltyEnabled;

    @JsonIgnore
    @Hidden
    @Setter(lombok.AccessLevel.NONE)
    private final Set<String> provided = new HashSet<>();

    public boolean isProvided(String field) {
        return provided.contains(field);
    }

    public void setTitle(String title) {
        this.title = ValidationRules.trim(title);
    }

    public void setDescription(String description) {
        provided.add("description");
        this.description = description;
    }

    public void setLocation(String location) {
        provided.add("location");
        this.location = location;
    }

    public void setOnlineLink(String onlineLink) {
        provided.add("onlineLink");
        this.onlineLink = onlineLink;
    }

    public void setRegisterOpenAt(Instant registerOpenAt) {
        provided.add("registerOpenAt");
        this.registerOpenAt = registerOpenAt;
    }

    public void setRegisterCloseAt(Instant registerCloseAt) {
        provided.add("registerCloseAt");
        this.registerCloseAt = registerCloseAt;
    }

    public void setReminderHours2(Integer reminderHours2) {
        provided.add("reminderHours2");
        this.reminderHours2 = reminderHours2;
    }
}
