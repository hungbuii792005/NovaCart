package com.ecommerce.common.cache;

import com.ecommerce.product.dto.ProductResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.SimpleCacheErrorHandler;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.Map;

@Configuration
@EnableCaching
public class RedisCacheConfig implements CachingConfigurer {
    private static final Logger log = LoggerFactory.getLogger(RedisCacheConfig.class);

    @Bean
    RedisCacheManager redisCacheManager(RedisConnectionFactory connectionFactory, ObjectMapper objectMapper,
                                        @Value("${app.cache.product-detail-ttl-seconds:600}") long ttlSeconds) {
        Jackson2JsonRedisSerializer<ProductResponse> serializer = new Jackson2JsonRedisSerializer<>(objectMapper, ProductResponse.class);
        RedisCacheConfiguration productDetail = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofSeconds(ttlSeconds))
                .disableCachingNullValues()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(productDetail)
                .withInitialCacheConfigurations(Map.of("product-detail", productDetail))
                .build();
    }

    @Bean
    CacheErrorHandler cacheErrorHandler() {
        return new SimpleCacheErrorHandler() {
            @Override public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) { log.warn("Redis cache read unavailable for {}:{}; falling back to PostgreSQL", cache.getName(), key); }
            @Override public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) { log.warn("Redis cache write unavailable for {}; continuing without cache", cache.getName()); }
            @Override public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) { log.warn("Redis cache eviction unavailable for {}; database remains source of truth", cache.getName()); }
            @Override public void handleCacheClearError(RuntimeException exception, Cache cache) { log.warn("Redis cache clear unavailable for {}; database remains source of truth", cache.getName()); }
        };
    }

    @Override
    public CacheErrorHandler errorHandler() { return cacheErrorHandler(); }
}
