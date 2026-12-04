-- One-off migration for a database created before products had sizes and colors as variants.
-- Stop the backend, run this once, then start the new backend:
--   docker exec -i webstore-mysql mysql -uwebstore -pwebstore webstore < database/migrate-to-variants.sql
-- A new, empty database doesn't need it: Hibernate creates the tables and DataSeeder fills them.

-- 1. One stock row per product, size and color. Each existing product becomes one variant
--    with its old size, color and initial quantity.
CREATE TABLE product_variants (
  id bigint NOT NULL AUTO_INCREMENT,
  initial_quantity int NOT NULL,
  product_id bigint NOT NULL,
  size_id bigint NOT NULL,
  color_id bigint NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_product_variants_product_size_color (product_id, size_id, color_id),
  CONSTRAINT fk_product_variants_product FOREIGN KEY (product_id) REFERENCES products (id),
  CONSTRAINT fk_product_variants_size FOREIGN KEY (size_id) REFERENCES sizes (id),
  CONSTRAINT fk_product_variants_color FOREIGN KEY (color_id) REFERENCES colors (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO product_variants (product_id, size_id, color_id, initial_quantity)
SELECT id, size_id, color_id, initial_quantity FROM products;

-- 2. Order lines remember the size and color bought. Old lines get the product's old size and color.
ALTER TABLE order_items ADD COLUMN size_id bigint NULL, ADD COLUMN color_id bigint NULL;

UPDATE order_items oi JOIN products p ON p.id = oi.product_id
SET oi.size_id = p.size_id, oi.color_id = p.color_id;

ALTER TABLE order_items
  MODIFY size_id bigint NOT NULL,
  MODIFY color_id bigint NOT NULL,
  ADD CONSTRAINT fk_order_items_size FOREIGN KEY (size_id) REFERENCES sizes (id),
  ADD CONSTRAINT fk_order_items_color FOREIGN KEY (color_id) REFERENCES colors (id);

-- 3. Size, color and stock no longer live on the product.
ALTER TABLE products
  DROP FOREIGN KEY FKebociq5k3b2tkcxh3q5dg4eed,
  DROP FOREIGN KEY FKjtp03phh84ohguj0rhvlk81g7;
ALTER TABLE products DROP COLUMN color_id, DROP COLUMN size_id, DROP COLUMN initial_quantity;
