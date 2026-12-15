package com.eventhub.category.service;

import com.eventhub.category.dto.CategoryCreateDTO;
import com.eventhub.category.dto.CategoryUpdateDTO;
import com.eventhub.category.vo.CategoryDetailVO;
import com.eventhub.category.vo.CategoryListVO;

import java.util.List;

public interface CategoryService {

    List<CategoryListVO> listPublic();

    List<CategoryListVO> listAdmin();

    CategoryDetailVO getById(Long id);

    CategoryDetailVO create(CategoryCreateDTO dto);

    CategoryDetailVO update(Long id, CategoryUpdateDTO dto);

    void delete(Long id);
}
