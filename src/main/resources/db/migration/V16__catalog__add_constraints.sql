-- ========================================
-- Catalog Context - Additional Constraints
-- ========================================
-- Ensure data integrity for reimplemented catalog

-- Ensure product description is not null (was nullable before)
UPDATE catalog.products SET description = '' WHERE description IS NULL;
ALTER TABLE catalog.products ALTER COLUMN description SET NOT NULL;

-- Ensure price is positive (not just >= 0)
ALTER TABLE catalog.products DROP CONSTRAINT IF EXISTS products_price_check;
ALTER TABLE catalog.products ADD CONSTRAINT chk_product_price_positive
    CHECK (price_amount > 0);

-- Ensure stock quantity is non-negative (reinforce)
ALTER TABLE catalog.products DROP CONSTRAINT IF EXISTS products_stock_quantity_check;
ALTER TABLE catalog.products ADD CONSTRAINT chk_product_stock_nonnegative
    CHECK (stock_quantity >= 0);

-- Add unique constraint on product_images (product_id, display_order)
-- Drop the old is_primary unique index if it conflicts
DROP INDEX IF EXISTS catalog.uq_product_primary_image;
CREATE UNIQUE INDEX IF NOT EXISTS uq_product_image_order
    ON catalog.product_images(product_id, display_order);
