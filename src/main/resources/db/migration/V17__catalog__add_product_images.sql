-- ========================================
-- Catalog Context - Product Images Table
-- ========================================
-- Stores image URLs for products with display ordering

CREATE TABLE IF NOT EXISTS catalog.product_images (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    display_order INT NOT NULL CHECK (display_order >= 1),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE(product_id, display_order)
);

CREATE INDEX IF NOT EXISTS product_images_product_idx ON catalog.product_images(product_id);
CREATE INDEX IF NOT EXISTS product_images_order_idx ON catalog.product_images(product_id, display_order);

COMMENT ON TABLE catalog.product_images IS 'Product images with display ordering';
COMMENT ON COLUMN catalog.product_images.product_id IS 'Owner product (logical reference)';
COMMENT ON COLUMN catalog.product_images.image_url IS 'Public URL to the image';
COMMENT ON COLUMN catalog.product_images.display_order IS 'Display order (1 = primary/thumbnail)';
