package com.ecommerce.product.repository;

import com.ecommerce.product.entity.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<ProductEntity, Long>, JpaSpecificationExecutor<ProductEntity> {
    boolean existsBySlug(String slug);

    boolean existsBySku(String sku);

    boolean existsBySlugAndIdNot(String slug, Long id);

    boolean existsBySkuAndIdNot(String sku, Long id);

    boolean existsByCategoryId(Long categoryId);

    List<ProductEntity> findByCategoryId(Long categoryId);

    @Query("select p from ProductEntity p join fetch p.category where p.id = :id")
    Optional<ProductEntity> findDetailById(@Param("id") Long id);

    @Query(value = "select * from products where status = :status order by created_at desc limit :limit", nativeQuery = true)
    List<ProductEntity> findLatestByStatusNative(@Param("status") String status, @Param("limit") int limit);
}
