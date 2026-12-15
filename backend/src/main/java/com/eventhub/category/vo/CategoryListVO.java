package com.eventhub.category.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CategoryListVO {

    private Long id;
    private String name;
    private String description;
    private Boolean isVisible;
}
