package com.eventhub.feedback.vo;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class FeedbackVO {

    private Long id;
    private String registrationCode;
    private Integer rating;
    private String comment;
    private Instant createdAt;
}
