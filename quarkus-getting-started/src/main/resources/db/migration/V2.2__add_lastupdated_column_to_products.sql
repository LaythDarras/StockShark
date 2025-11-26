ALTER TABLE products ADD COLUMN lastupdated TIMESTAMP;

-- Optionally, update existing rows to set lastupdated to current timestamp or created_at
UPDATE products SET lastupdated = CURRENT_TIMESTAMP WHERE lastupdated IS NULL;
