package com.ecommerce.category.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.ecommerce.category.dto.CategoryRequest;
import com.ecommerce.category.entity.CategoryStatus;
import com.ecommerce.category.mapper.CategoryMapper;
import com.ecommerce.category.repository.CategoryRepository;
import com.ecommerce.common.exception.ConflictException;
import com.ecommerce.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ProductRepository productRepository;

    private CategoryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CategoryServiceImpl(categoryRepository, productRepository, new CategoryMapper());
    }

    @Test
    void rejectsDuplicateName() {
        when(categoryRepository.existsByNameIgnoreCase("Electronics")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CategoryRequest("Electronics", "electronics", null, CategoryStatus.ACTIVE)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void rejectsDeletingCategoryWithProducts() {
        var category = new com.ecommerce.category.entity.CategoryEntity();
        category.setId(1L);
        when(categoryRepository.findById(1L)).thenReturn(java.util.Optional.of(category));
        when(productRepository.existsByCategoryId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void rejectsInvalidSortField() {
        assertThatThrownBy(() -> service.findAll(0, 20, "password,DESC"))
                .isInstanceOf(com.ecommerce.common.exception.BusinessException.class);
    }
}
