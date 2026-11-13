ALTER TABLE products ADD COLUMN sku VARCHAR(80);

UPDATE products
SET sku = 'LEGACY-' || id
WHERE sku IS NULL;

ALTER TABLE products ALTER COLUMN sku SET NOT NULL;
ALTER TABLE products ADD CONSTRAINT uk_products_sku UNIQUE (sku);
