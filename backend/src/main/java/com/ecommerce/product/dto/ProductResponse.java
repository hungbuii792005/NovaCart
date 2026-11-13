package com.ecommerce.product.dto;

import com.ecommerce.product.entity.ProductStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ProductResponse(
        Long id,
        Long categoryId,
        String categoryName,
        String name,
        String slug,
        String sku,
        String description,
        BigDecimal price,
        Integer stock,
        ProductStatus status,
        Long version,
        List<ProductImageResponse> images,
        Instant createdAt,
        Instant updatedAt
) {
    public record ProductImageResponse(
            Long id,
            String imageUrl,
            String altText,
            Integer sortOrder
    ) {
    }
}
