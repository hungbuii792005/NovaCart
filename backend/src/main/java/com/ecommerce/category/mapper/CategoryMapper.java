package com.ecommerce.category.mapper;

import com.ecommerce.category.dto.CategoryRequest;
import com.ecommerce.category.dto.CategoryResponse;
import com.ecommerce.category.entity.CategoryEntity;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {
    public CategoryEntity toEntity(CategoryRequest request) {
        CategoryEntity entity = new CategoryEntity();
        updateEntity(entity, request);
        return entity;
    }

    public void updateEntity(CategoryEntity entity, CategoryRequest request) {
        entity.setName(request.name().trim());
        entity.setSlug(request.slug().trim());
        entity.setDescription(request.description());
        entity.setStatus(request.status());
    }

    public CategoryResponse toResponse(CategoryEntity entity) {
        return new CategoryResponse(entity.getId(), entity.getName(), entity.getSlug(), entity.getDescription(),
                entity.getStatus(), entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
