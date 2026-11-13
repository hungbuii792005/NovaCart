package com.ecommerce.product.specification;

import com.ecommerce.category.entity.CategoryEntity;
import com.ecommerce.product.entity.ProductEntity;
import com.ecommerce.product.entity.ProductStatus;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import java.math.BigDecimal;

public final class ProductSpecification {
    private ProductSpecification() {
    }

    public static Specification<ProductEntity> publiclyVisible() {
        return (root, query, builder) -> builder.equal(root.get("status"), ProductStatus.ACTIVE);
    }

    public static Specification<ProductEntity> status(ProductStatus status) {
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }

    public static Specification<ProductEntity> keyword(String keyword) {
        return (root, query, builder) -> {
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            return builder.or(
                    builder.like(builder.lower(root.get("name")), pattern),
                    builder.like(builder.lower(root.get("sku")), pattern));
        };
    }

    public static Specification<ProductEntity> categoryId(Long categoryId) {
        return (root, query, builder) -> builder.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<ProductEntity> categorySlug(String categorySlug) {
        return (root, query, builder) -> {
            Join<ProductEntity, CategoryEntity> category = root.join("category", JoinType.INNER);
            return builder.equal(builder.lower(category.get("slug")), categorySlug.trim().toLowerCase());
        };
    }

    public static Specification<ProductEntity> priceGreaterThanOrEqual(BigDecimal minPrice) {
        return (root, query, builder) -> builder.greaterThanOrEqualTo(root.get("price"), minPrice);
    }

    public static Specification<ProductEntity> priceLessThanOrEqual(BigDecimal maxPrice) {
        return (root, query, builder) -> builder.lessThanOrEqualTo(root.get("price"), maxPrice);
    }
}
