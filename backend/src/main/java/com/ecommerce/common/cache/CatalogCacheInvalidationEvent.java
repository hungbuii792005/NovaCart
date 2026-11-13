package com.ecommerce.common.cache;

public record CatalogCacheInvalidationEvent(Long productId, boolean clearAllProductDetails) {
    public static CatalogCacheInvalidationEvent product(Long productId) { return new CatalogCacheInvalidationEvent(productId, false); }
    public static CatalogCacheInvalidationEvent allProducts() { return new CatalogCacheInvalidationEvent(null, true); }
}
