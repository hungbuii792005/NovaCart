package com.ecommerce.product.mapper;

import com.ecommerce.product.dto.ProductImageRequest;
import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.entity.ProductEntity;
import com.ecommerce.product.entity.ProductImageEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProductMapper {
    public ProductEntity toEntity(ProductRequest request) {
        ProductEntity entity = new ProductEntity();
        updateEntity(entity, request);
        return entity;
    }

    public void updateEntity(ProductEntity entity, ProductRequest request) {
        entity.setName(request.name().trim());
        entity.setSlug(request.slug().trim());
        entity.setSku(request.sku().trim());
        entity.setDescription(request.description());
        entity.setPrice(request.price());
        entity.setStock(request.stock());
        entity.setStatus(request.status());
    }

    public ProductImageEntity imageEntity(ProductEntity product, ProductImageRequest request) {
        ProductImageEntity image = new ProductImageEntity();
        image.setProduct(product);
        image.setImageUrl(request.imageUrl().trim());
        image.setAltText(request.altText());
        image.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        return image;
    }

    public ProductResponse toResponse(ProductEntity entity, List<ProductImageEntity> images) {
        return new ProductResponse(entity.getId(), entity.getCategory().getId(), entity.getCategory().getName(),
                entity.getName(), entity.getSlug(), entity.getSku(), entity.getDescription(), entity.getPrice(),
                entity.getStock(), entity.getStatus(), entity.getVersion(), images.stream()
                .map(image -> new ProductResponse.ProductImageResponse(image.getId(), image.getImageUrl(), image.getAltText(), image.getSortOrder()))
                .toList(), entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
