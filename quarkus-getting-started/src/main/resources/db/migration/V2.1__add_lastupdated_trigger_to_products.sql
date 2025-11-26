CREATE OR REPLACE FUNCTION update_lastupdated_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.lastupdated = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS update_products_lastupdated ON products;

CREATE TRIGGER update_products_lastupdated
BEFORE UPDATE ON products
FOR EACH ROW
EXECUTE PROCEDURE update_lastupdated_column();