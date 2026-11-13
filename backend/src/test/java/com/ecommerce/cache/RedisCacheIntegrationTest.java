package com.ecommerce.cache;

import com.ecommerce.category.entity.CategoryEntity;
import com.ecommerce.category.entity.CategoryStatus;
import com.ecommerce.category.repository.CategoryRepository;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.entity.ProductEntity;
import com.ecommerce.product.entity.ProductStatus;
import com.ecommerce.product.repository.ProductRepository;
import com.ecommerce.product.service.ProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {"app.security.jwt.secret=test-only-secret-with-at-least-32-characters", "app.cache.product-detail-ttl-seconds=600"})
@EnabledIfEnvironmentVariable(named = "RUN_REDIS_INTEGRATION", matches = "true")
class RedisCacheIntegrationTest {
    @Autowired private ProductService productService;
    @Autowired private ProductRepository productRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private CacheManager cacheManager;
    @Autowired private StringRedisTemplate redisTemplate;

    @Test
    void cachesProductDetailWithTtlAndInvalidatesAfterEviction() {
        String key = UUID.randomUUID().toString().replace("-", "");
        CategoryEntity category = new CategoryEntity(); category.setName("Redis Category " + key); category.setSlug("redis-category-" + key); category.setStatus(CategoryStatus.ACTIVE); category = categoryRepository.saveAndFlush(category);
        ProductEntity product = new ProductEntity(); product.setCategory(category); product.setName("Redis Product " + key); product.setSlug("redis-product-" + key); product.setSku("REDIS-" + key); product.setPrice(new BigDecimal("10.00")); product.setStock(5); product.setStatus(ProductStatus.ACTIVE); product = productRepository.saveAndFlush(product);
        var cache = cacheManager.getCache("product-detail"); assertNotNull(cache); cache.clear();

        ProductResponse first = productService.findById(product.getId());
        assertEquals(product.getName(), first.name());
        String redisKey = "product-detail::" + product.getId();
        assertNotNull(redisTemplate.opsForValue().get(redisKey));
        assertTrue(redisTemplate.getExpire(redisKey, TimeUnit.SECONDS) > 0);

        product.setName("Redis Product Updated " + key); productRepository.saveAndFlush(product);
        assertEquals(first.name(), productService.findById(product.getId()).name());
        cache.evict(product.getId());
        assertEquals(product.getName(), productService.findById(product.getId()).name());

        productRepository.findById(product.getId()).ifPresent(productRepository::delete); productRepository.flush();
        categoryRepository.findById(category.getId()).ifPresent(categoryRepository::delete); categoryRepository.flush();
    }
}
