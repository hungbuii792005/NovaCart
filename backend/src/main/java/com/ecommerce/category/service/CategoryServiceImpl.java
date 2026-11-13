package com.ecommerce.category.service;

import java.util.Set;

import com.ecommerce.category.dto.CategoryRequest;
import com.ecommerce.category.dto.CategoryResponse;
import com.ecommerce.category.entity.CategoryEntity;
import com.ecommerce.category.mapper.CategoryMapper;
import com.ecommerce.category.repository.CategoryRepository;
import com.ecommerce.common.dto.PageResponse;
import com.ecommerce.common.cache.CatalogCacheInvalidationEvent;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.exception.ConflictException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.product.repository.ProductRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryServiceImpl implements CategoryService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> SORT_FIELDS = Set.of("id", "name", "slug", "createdAt", "updatedAt", "status");

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CategoryMapper categoryMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Autowired
    public CategoryServiceImpl(CategoryRepository categoryRepository, ProductRepository productRepository, CategoryMapper categoryMapper,
                               ApplicationEventPublisher eventPublisher) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.categoryMapper = categoryMapper;
        this.eventPublisher = eventPublisher;
    }

    public CategoryServiceImpl(CategoryRepository categoryRepository, ProductRepository productRepository, CategoryMapper categoryMapper) {
        this(categoryRepository, productRepository, categoryMapper, event -> { });
    }

    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        ensureUnique(request.name(), request.slug(), null);
        CategoryResponse response = categoryMapper.toResponse(categoryRepository.save(categoryMapper.toEntity(request)));
        eventPublisher.publishEvent(CatalogCacheInvalidationEvent.allProducts());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CategoryResponse> findAll(int page, int size, String sort) {
        Pageable pageable = pageable(page, size, sort);
        var result = categoryRepository.findAll(pageable).map(categoryMapper::toResponse);
        return new PageResponse<>(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.getSort().stream().map(order -> order.getProperty() + "," + order.getDirection()).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse findById(Long id) {
        return categoryRepository.findById(id).map(categoryMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("category.notFound"));
    }

    @Override
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        CategoryEntity entity = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("category.notFound"));
        ensureUnique(request.name(), request.slug(), id);
        categoryMapper.updateEntity(entity, request);
        eventPublisher.publishEvent(CatalogCacheInvalidationEvent.allProducts());
        return categoryMapper.toResponse(entity);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        CategoryEntity entity = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("category.notFound"));
        if (productRepository.existsByCategoryId(id)) {
            throw new ConflictException("category.hasProducts");
        }
        categoryRepository.delete(entity);
        eventPublisher.publishEvent(CatalogCacheInvalidationEvent.allProducts());
    }

    private void ensureUnique(String name, String slug, Long currentId) {
        boolean duplicateName = currentId == null
                ? categoryRepository.existsByNameIgnoreCase(name.trim())
                : categoryRepository.existsByNameIgnoreCaseAndIdNot(name.trim(), currentId);
        boolean duplicateSlug = currentId == null
                ? categoryRepository.existsBySlug(slug.trim())
                : categoryRepository.existsBySlugAndIdNot(slug.trim(), currentId);
        if (duplicateName) {
            throw new ConflictException("category.nameExists");
        }
        if (duplicateSlug) {
            throw new ConflictException("category.slugExists");
        }
    }

    private Pageable pageable(int page, int size, String sort) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessException("pagination.invalid");
        }
        String[] parts = sort == null || sort.isBlank() ? new String[]{"createdAt", "DESC"} : sort.split(",", 2);
        if (!SORT_FIELDS.contains(parts[0])) {
            throw new BusinessException("pagination.invalidSort");
        }
        Sort.Direction direction = parts.length > 1 ? Sort.Direction.fromOptionalString(parts[1]).orElse(null) : Sort.Direction.ASC;
        if (direction == null) {
            throw new BusinessException("pagination.invalidSort");
        }
        return PageRequest.of(page, size, Sort.by(direction, parts[0]));
    }
}
