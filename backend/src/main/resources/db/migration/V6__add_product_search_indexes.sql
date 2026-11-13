CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX idx_products_name_trgm ON products USING gin (LOWER(name) gin_trgm_ops);
CREATE INDEX idx_products_sku_trgm ON products USING gin (LOWER(sku) gin_trgm_ops);
CREATE INDEX idx_products_category_status_price ON products (category_id, status, price);
