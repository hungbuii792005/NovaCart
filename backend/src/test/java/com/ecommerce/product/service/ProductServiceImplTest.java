package com.ecommerce.product.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.ecommerce.category.repository.CategoryRepository;
import com.ecommerce.common.exception.ConflictException;
import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.entity.ProductStatus;
import com.ecommerce.product.mapper.ProductMapper;
import com.ecommerce.product.repository.ProductImageRepository;
import com.ecommerce.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {
    @Mock
    private ProductRepository productRepository;
    @Mock
    private ProductImageRepository productImageRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private com.ecommerce.cart.repository.CartItemRepository cartItemRepository;

    private ProductServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ProductServiceImpl(productRepository, productImageRepository, categoryRepository, cartItemRepository, new ProductMapper());
    }

    @Test
    void rejectsDuplicateSku() {
        when(productRepository.existsBySku("SKU-1")).thenReturn(true);
        ProductRequest request = new ProductRequest(1L, "Phone", "phone", "SKU-1", null,
                new BigDecimal("10.00"), 2, ProductStatus.ACTIVE, null);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(ConflictException.class);
    }

    @Test
    void rejectsInvalidSortField() {
        assertThatThrownBy(() -> service.findAll(0, 20, "password,DESC"))
                .isInstanceOf(com.ecommerce.common.exception.BusinessException.class);
    }
}
