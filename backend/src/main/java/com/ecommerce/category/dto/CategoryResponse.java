package com.ecommerce.category.dto;

import com.ecommerce.category.entity.CategoryStatus;

import java.time.Instant;

public record CategoryResponse(
        Long id,
        String name,
        String slug,
        String description,
        CategoryStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
