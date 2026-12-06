package com.ecommerce.common.cache;

import org.springframework.cache.CacheManager;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CatalogCacheInvalidationListener {
    private final CacheManager cacheManager;
    private final CacheErrorHandler errorHandler;

    public CatalogCacheInvalidationListener(CacheManager cacheManager, CacheErrorHandler errorHandler) {
        this.cacheManager = cacheManager;
        this.errorHandler = errorHandler;
    }


    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void invalidate(CatalogCacheInvalidationEvent event) {
        var cache = cacheManager.getCache("product-detail");
        if (cache == null) return;
        if (event.clearAllProductDetails()) {
            try {
                cache.clear();
            } catch (RuntimeException exception) {
                errorHandler.handleCacheClearError(exception, cache);
            }
        } else {
            try {
                cache.evict(event.productId());
            } catch (RuntimeException exception) {
                errorHandler.handleCacheEvictError(exception, cache, event.productId());
            }
        }
    }
}
