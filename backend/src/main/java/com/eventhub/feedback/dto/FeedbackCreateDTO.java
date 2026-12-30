package com.eventhub.feedback.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FeedbackCreateDTO {

    @NotNull(message = "Chọn số sao từ 1 đến 5")
    @Min(value = 1, message = "Chọn số sao từ 1 đến 5")
    @Max(value = 5, message = "Chọn số sao từ 1 đến 5")
    private Integer rating;

    @Size(max = 500, message = "Nhận xét tối đa 500 ký tự")
    private String comment;
}
