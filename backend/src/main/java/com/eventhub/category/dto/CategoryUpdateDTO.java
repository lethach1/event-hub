package com.eventhub.category.dto;

import com.eventhub.common.validation.ValidationRules;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CategoryUpdateDTO {

    @Size(min = 1, max = 100, message = "Tên danh mục từ 1 đến 100 ký tự")
    private String name;

    @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
    private String description;

    private Boolean isVisible;

    public void setName(String name) {
        this.name = ValidationRules.trim(name);
    }
}
