package com.ecommerce.product.service;

import com.ecommerce.common.dto.PageResponse;
import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.entity.ProductStatus;

import java.math.BigDecimal;

public interface ProductService {
    ProductResponse create(ProductRequest request);

    PageResponse<ProductResponse> findAll(String keyword, Long categoryId, String categorySlug,
                                          BigDecimal minPrice, BigDecimal maxPrice, ProductStatus status,
                                          int page, int size, String sort);

    PageResponse<ProductResponse> findAllAdmin(String keyword, ProductStatus status, int page, int size, String sort);

    default PageResponse<ProductResponse> findAll(int page, int size, String sort) {
        return findAll(null, null, null, null, null, null, page, size, sort);
    }

    ProductResponse findById(Long id);

    ProductResponse update(Long id, ProductRequest request);

    void delete(Long id);
}
