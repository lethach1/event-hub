package com.eventhub.feedback.vo;

import com.eventhub.feedback.entity.Feedback;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/** Nhận xét hiển thị công khai: tên người đánh giá, số sao, nội dung, ngày (UC-11). */
@Getter
@Builder
public class ReviewVO {

    private String reviewerName;
    private Integer rating;
    private String comment;
    private Instant createdAt;

    public static ReviewVO of(Feedback feedback) {
        return ReviewVO.builder()
                .reviewerName(feedback.getRegistration().getUser().getFullName())
                .rating(feedback.getRating().intValue())
                .comment(feedback.getComment())
                .createdAt(feedback.getCreatedAt())
                .build();
    }
}
