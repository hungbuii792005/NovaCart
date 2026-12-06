package com.ecommerce.product.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.ecommerce.category.entity.CategoryEntity;
import com.ecommerce.category.repository.CategoryRepository;
import com.ecommerce.cart.repository.CartItemRepository;
import com.ecommerce.common.dto.PageResponse;
import com.ecommerce.common.cache.CatalogCacheInvalidationEvent;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.exception.ConflictException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.entity.ProductEntity;
import com.ecommerce.product.entity.ProductImageEntity;
import com.ecommerce.product.entity.ProductStatus;
import com.ecommerce.product.mapper.ProductMapper;
import com.ecommerce.product.repository.ProductImageRepository;
import com.ecommerce.product.repository.ProductRepository;
import com.ecommerce.product.specification.ProductSpecification;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductServiceImpl implements ProductService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> SORT_FIELDS = Set.of("id", "name", "slug", "sku", "price", "stock", "createdAt", "updatedAt", "status");

    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final CategoryRepository categoryRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductMapper productMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Autowired
    public ProductServiceImpl(ProductRepository productRepository, ProductImageRepository productImageRepository,
                              CategoryRepository categoryRepository, CartItemRepository cartItemRepository, ProductMapper productMapper,
                              ApplicationEventPublisher eventPublisher) {
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
        this.categoryRepository = categoryRepository;
        this.cartItemRepository = cartItemRepository;
        this.productMapper = productMapper;
        this.eventPublisher = eventPublisher;
    }

    public ProductServiceImpl(ProductRepository productRepository, ProductImageRepository productImageRepository,
                              CategoryRepository categoryRepository, CartItemRepository cartItemRepository, ProductMapper productMapper) {
        this(productRepository, productImageRepository, categoryRepository, cartItemRepository, productMapper, event -> { });
    }

    @Override
    @Transactional
    public ProductResponse create(ProductRequest request) {
        ensureUnique(request.slug(), request.sku(), null);
        CategoryEntity category = category(request.categoryId());
        ProductEntity product = productMapper.toEntity(request);
        product.setCategory(category);
        ProductEntity saved = productRepository.save(product);
        saveImages(saved, request);
        eventPublisher.publishEvent(CatalogCacheInvalidationEvent.product(saved.getId()));
        return response(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> findAll(String keyword, Long categoryId, String categorySlug,
                                                 java.math.BigDecimal minPrice, java.math.BigDecimal maxPrice,
                                                 ProductStatus status, int page, int size, String sort) {
        validateFilters(keyword, categoryId, categorySlug, minPrice, maxPrice, status);
        var specification = ProductSpecification.publiclyVisible();
        if (keyword != null && !keyword.isBlank()) {
            specification = specification.and(ProductSpecification.keyword(keyword));
        }
        if (categoryId != null) {
            specification = specification.and(ProductSpecification.categoryId(categoryId));
        }
        if (categorySlug != null && !categorySlug.isBlank()) {
            specification = specification.and(ProductSpecification.categorySlug(categorySlug));
        }
        if (minPrice != null) {
            specification = specification.and(ProductSpecification.priceGreaterThanOrEqual(minPrice));
        }
        if (maxPrice != null) {
            specification = specification.and(ProductSpecification.priceLessThanOrEqual(maxPrice));
        }

        var result = productRepository.findAll(specification, pageable(page, size, sort));
        List<ProductEntity> products = result.getContent();
        Map<Long, List<ProductImageEntity>> imagesByProduct = products.isEmpty() ? Map.of() : productImageRepository
                .findByProductIdInOrderByProductIdAscSortOrderAsc(products.stream().map(ProductEntity::getId).toList())
                .stream().collect(Collectors.groupingBy(image -> image.getProduct().getId()));
        List<ProductResponse> content = products.stream()
                .map(product -> productMapper.toResponse(product, imagesByProduct.getOrDefault(product.getId(), List.of())))
                .toList();
        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(),
                result.getSort().stream().map(order -> order.getProperty() + "," + order.getDirection()).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> findAllAdmin(String keyword, ProductStatus status, int page, int size, String sort) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) throw new BusinessException("pagination.invalid");
        String[] parts = sort == null || sort.isBlank() ? new String[]{"createdAt", "DESC"} : sort.split(",", 2);
        if (!SORT_FIELDS.contains(parts[0])) throw new BusinessException("pagination.invalidSort");
        Sort.Direction direction = parts.length > 1 ? Sort.Direction.fromOptionalString(parts[1]).orElse(null) : Sort.Direction.ASC;
        if (direction == null) throw new BusinessException("pagination.invalidSort");
        var specification = status == null ? org.springframework.data.jpa.domain.Specification.<ProductEntity>where(null) : ProductSpecification.status(status);
        if (keyword != null && !keyword.isBlank()) specification = specification.and(ProductSpecification.keyword(keyword));
        var result = productRepository.findAll(specification, PageRequest.of(page, size, Sort.by(direction, parts[0]).and(Sort.by(Sort.Direction.ASC, "id"))));
        Map<Long, List<ProductImageEntity>> imagesByProduct = result.isEmpty() ? Map.of() : productImageRepository
                .findByProductIdInOrderByProductIdAscSortOrderAsc(result.getContent().stream().map(ProductEntity::getId).toList())
                .stream().collect(Collectors.groupingBy(image -> image.getProduct().getId()));
        return new PageResponse<>(result.getContent().stream().map(product -> productMapper.toResponse(product, imagesByProduct.getOrDefault(product.getId(), List.of()))).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(), result.getSort().stream()
                .map(order -> order.getProperty() + "," + order.getDirection()).toList());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "product-detail", key = "#id", unless = "#result == null || #result.status().name() != 'ACTIVE'")
    public ProductResponse findById(Long id) {
        ProductEntity product = productRepository.findDetailById(id)
                .filter(item -> item.getStatus() == ProductStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("product.notFound"));
        return response(product);
    }

    @Override
    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        ProductEntity product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("product.notFound"));
        ensureUnique(request.slug(), request.sku(), id);
        product.setCategory(category(request.categoryId()));
        productMapper.updateEntity(product, request);
        if (request.images() != null) {
            productImageRepository.deleteByProductId(id);
            productImageRepository.flush();
            saveImages(product, request);
        }
        eventPublisher.publishEvent(CatalogCacheInvalidationEvent.product(id));
        return response(product);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        ProductEntity product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("product.notFound"));
        if (cartItemRepository.existsByProductId(id)) {
            throw new ConflictException("product.inCart");
        }
        productRepository.delete(product);
        eventPublisher.publishEvent(CatalogCacheInvalidationEvent.product(id));
    }

    private CategoryEntity category(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("category.notFound"));
    }

    private void saveImages(ProductEntity product, ProductRequest request) {
        if (request.images() == null || request.images().isEmpty()) {
            return;
        }
        productImageRepository.saveAll(request.images().stream()
                .map(image -> productMapper.imageEntity(product, image)).toList());
    }

    private ProductResponse response(ProductEntity product) {
        List<ProductImageEntity> images = productImageRepository.findByProductIdOrderBySortOrderAsc(product.getId());
        return productMapper.toResponse(product, images);
    }

    private void ensureUnique(String slug, String sku, Long currentId) {
        boolean duplicateSlug = currentId == null ? productRepository.existsBySlug(slug.trim()) : productRepository.existsBySlugAndIdNot(slug.trim(), currentId);
        boolean duplicateSku = currentId == null ? productRepository.existsBySku(sku.trim()) : productRepository.existsBySkuAndIdNot(sku.trim(), currentId);
        if (duplicateSlug) {
            throw new ConflictException("product.slugExists");
        }
        if (duplicateSku) {
            throw new ConflictException("product.skuExists");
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
        return PageRequest.of(page, size, Sort.by(direction, parts[0]).and(Sort.by(Sort.Direction.ASC, "id")));
    }

    private void validateFilters(String keyword, Long categoryId, String categorySlug,
                                 java.math.BigDecimal minPrice, java.math.BigDecimal maxPrice, ProductStatus status) {
        if (minPrice != null && minPrice.signum() < 0 || maxPrice != null && maxPrice.signum() < 0) {
            throw new BusinessException("product.priceFilterNonNegative");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BusinessException("product.priceFilterRange");
        }
        if (categoryId != null && !categoryRepository.existsById(categoryId)) {
            throw new ResourceNotFoundException("category.notFound");
        }
        if (categorySlug != null && !categorySlug.isBlank() && !categoryRepository.existsBySlug(categorySlug.trim())) {
            throw new ResourceNotFoundException("category.notFound");
        }
        if (status != null && status != ProductStatus.ACTIVE) {
            throw new BusinessException("product.publicOnlyActive");
        }
    }
}
