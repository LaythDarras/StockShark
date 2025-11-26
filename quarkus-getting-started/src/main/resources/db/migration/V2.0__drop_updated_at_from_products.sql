ALTER TABLE products DROP COLUMN IF EXISTS updated_at;

DROP TRIGGER IF EXISTS update_products_updated_at ON products;
DROP FUNCTION IF EXISTS update_updated_at_column();
