package com.enterprise.procurement.category;

import com.enterprise.procurement.common.exception.BusinessRuleException;
import com.enterprise.procurement.common.exception.DuplicateResourceException;
import com.enterprise.procurement.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    @Override
    public CategoryResponse createCategory(CategoryRequest request) {
        log.info("Creating category with code: {}", request.getCategoryCode());

        if (categoryRepository.existsByCategoryCode(request.getCategoryCode())) {
            throw new DuplicateResourceException("Category", "categoryCode", request.getCategoryCode());
        }

        Category parent = null;
        if (request.getParentCategoryId() != null) {
            parent = categoryRepository.findById(request.getParentCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent Category", "id", request.getParentCategoryId()));
        }

        Category category = Category.builder()
                .categoryCode(request.getCategoryCode().toUpperCase())
                .name(request.getName())
                .description(request.getDescription())
                .parentCategory(parent)
                .spendingLimit(request.getSpendingLimit())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        Category saved = categoryRepository.save(category);
        return CategoryResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));
        return CategoryResponse.fromEntity(category);
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse getCategoryByCode(String code) {
        Category category = categoryRepository.findByCategoryCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "categoryCode", code));
        return CategoryResponse.fromEntity(category);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getRootCategories() {
        return categoryRepository.findByParentCategoryIsNullAndActiveTrue()
                .stream()
                .map(CategoryResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getSubCategories(Long parentId) {
        return categoryRepository.findByParentCategoryIdAndActiveTrue(parentId)
                .stream()
                .map(CategoryResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CategoryResponse> getAllCategories(int page, int size, String sortBy, String sortDir, String search, Boolean active) {
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ?
                Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        String trimmed = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        return categoryRepository.searchCategories(trimmed, active, pageable)
                .map(CategoryResponse::fromEntity);
    }

    @Override
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));

        if (categoryRepository.existsByCategoryCodeAndIdNot(request.getCategoryCode(), id)) {
            throw new DuplicateResourceException("Category", "categoryCode", request.getCategoryCode());
        }

        if (request.getParentCategoryId() != null) {
            if (request.getParentCategoryId().equals(id)) {
                throw new BusinessRuleException("A category cannot be its own parent");
            }
            Category parent = categoryRepository.findById(request.getParentCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent Category", "id", request.getParentCategoryId()));
            category.setParentCategory(parent);
        } else {
            category.setParentCategory(null);
        }

        category.setCategoryCode(request.getCategoryCode().toUpperCase());
        category.setName(request.getName());
        category.setDescription(request.getDescription());
        category.setSpendingLimit(request.getSpendingLimit());
        if (request.getActive() != null) {
            category.setActive(request.getActive());
        }

        Category updated = categoryRepository.save(category);
        return CategoryResponse.fromEntity(updated);
    }

    @Override
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));

        List<Category> children = categoryRepository.findByParentCategoryIdAndActiveTrue(id);
        if (!children.isEmpty()) {
            throw new BusinessRuleException("Cannot delete or deactivate category while active child categories exist");
        }

        category.setActive(false);
        categoryRepository.save(category);
    }
}
