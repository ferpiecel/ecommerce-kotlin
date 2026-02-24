-- ========================================
-- Catalog Context - Evolve Products Schema
-- ========================================
-- Add status column (replaces is_active boolean), version for optimistic locking

-- Add status column with default ACTIVE for existing rows
ALTER TABLE catalog.products ADD COLUMN IF NOT EXISTS status VARCHAR(20);

-- Migrate existing data: is_active=true -> ACTIVE, is_active=false -> INACTIVE
UPDATE catalog.products SET status = CASE WHEN is_active = TRUE THEN 'ACTIVE' ELSE 'INACTIVE' END WHERE status IS NULL;

-- Make status NOT NULL with check constraint
ALTER TABLE catalog.products ALTER COLUMN status SET NOT NULL;
ALTER TABLE catalog.products ADD CONSTRAINT chk_product_status
    CHECK (status IN ('DRAFT', 'ACTIVE', 'INACTIVE', 'DELETED'));

-- Add version column for optimistic locking
ALTER TABLE catalog.products ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

-- Add featured column (rename from is_featured for consistency)
-- is_featured already exists, so we just add an alias index
CREATE INDEX IF NOT EXISTS idx_products_status ON catalog.products(status);

-- Rename price columns for Money value object pattern
ALTER TABLE catalog.products RENAME COLUMN price TO price_amount;
ALTER TABLE catalog.products RENAME COLUMN currency TO price_currency;

-- Update price column type to match data model
ALTER TABLE catalog.products ALTER COLUMN price_amount TYPE NUMERIC(19, 4);

-- Add depth column to categories
ALTER TABLE catalog.categories ADD COLUMN IF NOT EXISTS depth INT NOT NULL DEFAULT 0;
CREATE INDEX IF NOT EXISTS idx_categories_depth ON catalog.categories(depth);
