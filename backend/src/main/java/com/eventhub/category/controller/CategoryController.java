package com.eventhub.category.controller;

import com.eventhub.category.service.CategoryService;
import com.eventhub.category.vo.CategoryListVO;
import com.eventhub.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Categories")
@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "Danh sách danh mục công khai (chỉ hiển thị)")
    @GetMapping
    public ApiResponse<List<CategoryListVO>> listPublic() {
        return ApiResponse.ok(categoryService.listPublic());
    }
}
