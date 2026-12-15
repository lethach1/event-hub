package com.eventhub.category.mapper;

import com.eventhub.category.dto.CategoryCreateDTO;
import com.eventhub.category.dto.CategoryUpdateDTO;
import com.eventhub.category.entity.Category;
import com.eventhub.category.vo.CategoryDetailVO;
import com.eventhub.category.vo.CategoryListVO;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    Category toEntity(CategoryCreateDTO dto);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntity(CategoryUpdateDTO dto, @MappingTarget Category entity);

    CategoryListVO toListVO(Category entity);

    List<CategoryListVO> toListVOList(List<Category> entities);

    CategoryDetailVO toDetailVO(Category entity);
}
