CREATE OR REPLACE FUNCTION set_lastupdated_on_insert()
RETURNS TRIGGER AS $$
BEGIN
    NEW.lastupdated = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS set_products_lastupdated_insert ON products;

CREATE TRIGGER set_products_lastupdated_insert
BEFORE INSERT ON products
FOR EACH ROW
EXECUTE PROCEDURE set_lastupdated_on_insert();
UPDATE products
SET status = CASE
    WHEN current_stock < min_level THEN 'LOW_STOCK'
    WHEN current_stock >= min_level THEN 'IN_STOCK'
    ELSE NULL
END;
