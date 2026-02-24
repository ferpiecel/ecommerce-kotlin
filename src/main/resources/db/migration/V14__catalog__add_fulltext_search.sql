-- ========================================
-- Catalog Context - Full-Text Search
-- ========================================
-- Add tsvector column with weighted search (name > description > sku)

-- Add search_vector column
ALTER TABLE catalog.products ADD COLUMN IF NOT EXISTS search_vector tsvector;

-- Create GIN index for full-text search
CREATE INDEX IF NOT EXISTS idx_products_search_vector ON catalog.products USING GIN(search_vector);

-- Function to auto-update search_vector on insert/update
CREATE OR REPLACE FUNCTION catalog.update_products_search_vector()
RETURNS trigger AS $$
BEGIN
    NEW.search_vector :=
        setweight(to_tsvector('spanish', coalesce(NEW.name, '')), 'A') ||
        setweight(to_tsvector('spanish', coalesce(NEW.description, '')), 'B') ||
        setweight(to_tsvector('spanish', coalesce(NEW.sku, '')), 'C');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Create trigger
DROP TRIGGER IF EXISTS products_search_vector_update ON catalog.products;
CREATE TRIGGER products_search_vector_update
    BEFORE INSERT OR UPDATE OF name, description, sku ON catalog.products
    FOR EACH ROW EXECUTE FUNCTION catalog.update_products_search_vector();

-- Backfill search_vector for existing rows
UPDATE catalog.products SET search_vector =
    setweight(to_tsvector('spanish', coalesce(name, '')), 'A') ||
    setweight(to_tsvector('spanish', coalesce(description, '')), 'B') ||
    setweight(to_tsvector('spanish', coalesce(sku, '')), 'C');
