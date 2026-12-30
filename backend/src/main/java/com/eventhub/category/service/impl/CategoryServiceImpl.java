package com.eventhub.category.service.impl;

import com.eventhub.category.dto.CategoryCreateDTO;
import com.eventhub.category.dto.CategoryUpdateDTO;
import com.eventhub.category.entity.Category;
import com.eventhub.category.mapper.CategoryMapper;
import com.eventhub.category.repo.CategoryRepository;
import com.eventhub.category.service.CategoryService;
import com.eventhub.category.vo.CategoryDetailVO;
import com.eventhub.category.vo.CategoryListVO;
import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.exception.FieldValidationException;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final AuditService auditService;

    @Override
    public List<CategoryListVO> listPublic() {
        return categoryMapper.toListVOList(categoryRepository.findByIsVisibleTrueOrderByNameAsc());
    }

    @Override
    public List<CategoryListVO> listAdmin() {
        return categoryMapper.toListVOList(categoryRepository.findAll(Sort.by("name")));
    }

    @Override
    public CategoryDetailVO getById(Long id) {
        return categoryMapper.toDetailVO(findOrThrow(id));
    }

    @Override
    @Transactional
    public CategoryDetailVO create(CategoryCreateDTO dto) {
        if (categoryRepository.existsByNameIgnoreCase(dto.getName())) {
            throw new FieldValidationException("name", "Tên danh mục đã tồn tại");
        }
        Category entity = categoryMapper.toEntity(dto);
        entity.setName(dto.getName());
        if (entity.getIsVisible() == null) {
            entity.setIsVisible(true);
        }
        Category saved = categoryRepository.save(entity);
        CategoryDetailVO vo = categoryMapper.toDetailVO(saved);
        auditService.record(AuditAction.CREATE_CATEGORY, "CATEGORY", saved.getId(), null, vo);
        return vo;
    }

    @Override
    @Transactional
    public CategoryDetailVO update(Long id, CategoryUpdateDTO dto) {
        Category entity = findOrThrow(id);
        CategoryDetailVO before = categoryMapper.toDetailVO(entity);
        if (dto.getName() != null
                && categoryRepository.existsByNameIgnoreCaseAndIdNot(dto.getName(), id)) {
            throw new FieldValidationException("name", "Tên danh mục đã tồn tại");
        }
        categoryMapper.updateEntity(dto, entity);
        if (dto.getName() != null) {
            entity.setName(dto.getName());
        }
        Category saved = categoryRepository.save(entity);
        CategoryDetailVO after = categoryMapper.toDetailVO(saved);
        auditService.record(AuditAction.UPDATE_CATEGORY, "CATEGORY", saved.getId(), before, after);
        return after;
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Category entity = findOrThrow(id);
        if (categoryRepository.countEventsByCategoryId(id) > 0) {
            throw new BusinessException(MsgCode.MSG_42);
        }
        CategoryDetailVO before = categoryMapper.toDetailVO(entity);
        categoryRepository.delete(entity);
        auditService.record(AuditAction.DELETE_CATEGORY, "CATEGORY", id, before, null);
    }

    private Category findOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(MsgCode.CATEGORY_NOT_FOUND));
    }
}
