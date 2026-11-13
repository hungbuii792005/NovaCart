package com.ecommerce.common.cache;

import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CatalogCacheInvalidationListener {
    private final CacheManager cacheManager;

    public CatalogCacheInvalidationListener(CacheManager cacheManager) { this.cacheManager = cacheManager; }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void invalidate(CatalogCacheInvalidationEvent event) {
        var cache = cacheManager.getCache("product-detail");
        if (cache == null) return;
        if (event.clearAllProductDetails()) cache.clear();
        else cache.evict(event.productId());
    }
}
