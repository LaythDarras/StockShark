CREATE VIEW products_view AS
SELECT 
  id,
  name,
  category,
  current_stock AS "currentStock",
  min_level AS "minLevel", 
  unit_price AS "unitPrice",
  description
FROM products;
