package com.ecommerce.category.service;

import com.ecommerce.category.dto.CategoryRequest;
import com.ecommerce.category.dto.CategoryResponse;
import com.ecommerce.common.dto.PageResponse;

public interface CategoryService {
    CategoryResponse create(CategoryRequest request);

    PageResponse<CategoryResponse> findAll(int page, int size, String sort);

    CategoryResponse findById(Long id);

    CategoryResponse update(Long id, CategoryRequest request);

    void delete(Long id);
}
