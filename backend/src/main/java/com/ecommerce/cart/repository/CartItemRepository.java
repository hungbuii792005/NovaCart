package com.ecommerce.cart.repository;

import com.ecommerce.cart.entity.CartItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItemEntity, Long> {
    List<CartItemEntity> findByCartId(Long cartId);
    List<CartItemEntity> findByCartIdOrderByProductIdAsc(Long cartId);

    Optional<CartItemEntity> findByCartIdAndProductId(Long cartId, Long productId);

    boolean existsByProductId(Long productId);

    Optional<CartItemEntity> findByIdAndCartId(Long id, Long cartId);

    void deleteByCartId(Long cartId);
}
