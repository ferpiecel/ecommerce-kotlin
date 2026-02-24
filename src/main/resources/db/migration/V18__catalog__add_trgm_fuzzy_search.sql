-- ========================================
-- Catalog Context - Trigram Fuzzy Search
-- ========================================
-- Habilita pg_trgm para búsqueda fuzzy (errores de tipeo, coincidencias parciales)

CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Índice GIN trigram en nombre del producto (columna más importante para búsqueda)
CREATE INDEX IF NOT EXISTS idx_products_name_trgm
    ON catalog.products USING GIN (name gin_trgm_ops);

-- Índice GIN trigram en SKU
CREATE INDEX IF NOT EXISTS idx_products_sku_trgm
    ON catalog.products USING GIN (sku gin_trgm_ops);
