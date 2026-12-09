package com.enterprise.procurement.category;

import org.springframework.data.domain.Page;

import java.util.List;

public interface CategoryService {

    CategoryResponse createCategory(CategoryRequest request);

    CategoryResponse getCategoryById(Long id);

    CategoryResponse getCategoryByCode(String code);

    List<CategoryResponse> getRootCategories();

    List<CategoryResponse> getSubCategories(Long parentId);

    Page<CategoryResponse> getAllCategories(int page, int size, String sortBy, String sortDir, String search, Boolean active);

    CategoryResponse updateCategory(Long id, CategoryRequest request);

    void deleteCategory(Long id);
}
