package com.ecommerce.user.repository;

import com.ecommerce.user.entity.AddressEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface AddressRepository extends JpaRepository<AddressEntity, Long> {
    Optional<AddressEntity> findByIdAndUserId(Long id, Long userId);

    List<AddressEntity> findAllByUserIdOrderByDefaultAddressDescUpdatedAtDesc(Long userId);
}
