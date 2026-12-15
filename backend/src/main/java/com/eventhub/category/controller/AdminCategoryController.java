package com.eventhub.category.controller;

import com.eventhub.category.dto.CategoryCreateDTO;
import com.eventhub.category.dto.CategoryUpdateDTO;
import com.eventhub.category.service.CategoryService;
import com.eventhub.category.vo.CategoryDetailVO;
import com.eventhub.category.vo.CategoryListVO;
import com.eventhub.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Admin Categories")
@RestController
@RequestMapping("/api/v1/admin/categories")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "Danh sách tất cả danh mục (Admin)")
    @GetMapping
    public ApiResponse<List<CategoryListVO>> list() {
        return ApiResponse.ok(categoryService.listAdmin());
    }

    @Operation(summary = "Chi tiết danh mục")
    @GetMapping("/{id}")
    public ApiResponse<CategoryDetailVO> get(@PathVariable Long id) {
        return ApiResponse.ok(categoryService.getById(id));
    }

    @Operation(summary = "Tạo danh mục")
    @PostMapping
    public ApiResponse<CategoryDetailVO> create(@Valid @RequestBody CategoryCreateDTO dto) {
        return ApiResponse.ok(categoryService.create(dto));
    }

    @Operation(summary = "Cập nhật danh mục")
    @PutMapping("/{id}")
    public ApiResponse<CategoryDetailVO> update(@PathVariable Long id,
                                                @Valid @RequestBody CategoryUpdateDTO dto) {
        return ApiResponse.ok(categoryService.update(id, dto));
    }

    @Operation(summary = "Xóa danh mục (chỉ khi không còn sự kiện tham chiếu)")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return ApiResponse.ok();
    }
}
