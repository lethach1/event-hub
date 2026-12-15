package com.eventhub.category.vo;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CategoryDetailVO {

    private Long id;
    private String name;
    private String description;
    private Boolean isVisible;
    private Instant createdAt;
    private Instant updatedAt;
}
