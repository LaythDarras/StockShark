-- Update products table schema to match Product entity
ALTER TABLE products
-- Add missing columns
ADD COLUMN IF NOT EXISTS current_stock INTEGER NOT NULL DEFAULT 0,
ADD COLUMN IF NOT EXISTS min_level INTEGER,
ADD COLUMN IF NOT EXISTS unit_price DECIMAL(10,2),
-- Rename existing columns to match entity
ALTER COLUMN price RENAME TO unit_price,
-- Add unique constraint on product name
ADD CONSTRAINT uk_product_name UNIQUE (name);

-- Clean up existing duplicate products
DELETE FROM products p1
USING products p2
WHERE p1.id < p2.id
AND p1.name = p2.name;

-- Migrate existing stock data from stocks table
UPDATE products p
SET current_stock = s.quantity
FROM stocks s
WHERE p.id = s.product_id;

-- Drop unused stocks table (if no longer needed)
DROP TABLE IF EXISTS stocks CASCADE;
