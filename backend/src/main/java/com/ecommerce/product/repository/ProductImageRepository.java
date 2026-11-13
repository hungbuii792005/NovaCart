package com.ecommerce.product.repository;

import com.ecommerce.product.entity.ProductImageEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Collection;

public interface ProductImageRepository extends JpaRepository<ProductImageEntity, Long> {
    List<ProductImageEntity> findByProductIdOrderBySortOrderAsc(Long productId);

    List<ProductImageEntity> findByProductIdInOrderByProductIdAscSortOrderAsc(Collection<Long> productIds);

    void deleteByProductId(Long productId);
}
