-- Many stores can have the same product: product_catalog (shared) + store_products (per-store listing).

-- Shared product definition (name, description). Same product can be listed in many stores.
CREATE TABLE product_catalog (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(255) NOT NULL,
    description    VARCHAR(2000),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    old_product_id BIGINT  -- temporary, for migration only
);

-- Migrate existing products into catalog (keep old id for mapping).
INSERT INTO product_catalog (name, description, created_at, updated_at, old_product_id)
SELECT name, description, created_at, updated_at, id FROM products;

-- Drop temp column used for insert (we use it in JOINs below before dropping).
-- Link table: which products are in which store, with store-specific price/stock/category.
CREATE TABLE store_products (
    id             BIGSERIAL PRIMARY KEY,
    store_id       BIGINT NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    product_id     BIGINT NOT NULL REFERENCES product_catalog(id) ON DELETE CASCADE,
    category_id    BIGINT NOT NULL REFERENCES categories(id) ON DELETE RESTRICT,
    price          DECIMAL(12, 2) NOT NULL CHECK (price >= 0),
    stock          INT NOT NULL DEFAULT 0 CHECK (stock >= 0),
    seller         VARCHAR(255),
    restock_at     INT DEFAULT 10,
    supplier       VARCHAR(255),
    cost_price     DECIMAL(12, 2) CHECK (cost_price IS NULL OR cost_price >= 0),
    lead_time_days INT CHECK (lead_time_days IS NULL OR lead_time_days >= 0),
    archived_at    TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (store_id, product_id)
);
CREATE INDEX idx_store_products_store ON store_products(store_id);
CREATE INDEX idx_store_products_product ON store_products(product_id);
CREATE INDEX idx_store_products_category ON store_products(category_id);
CREATE INDEX idx_store_products_updated ON store_products(updated_at DESC);

-- One store_product per old product row (catalog already populated above).
INSERT INTO store_products (store_id, product_id, category_id, price, stock, seller, restock_at, supplier, cost_price, lead_time_days, archived_at, created_at, updated_at)
SELECT p.store_id, c.id, p.category_id, p.price, p.stock, p.seller, p.restock_at, p.supplier, p.cost_price, p.lead_time_days, p.archived_at, p.created_at, p.updated_at
FROM products p
JOIN product_catalog c ON c.old_product_id = p.id;

-- Point stock_movements at store_products (same store + catalog product as old product row).
ALTER TABLE stock_movements ADD COLUMN store_product_id BIGINT REFERENCES store_products(id) ON DELETE CASCADE;
UPDATE stock_movements sm SET store_product_id = (
    SELECT sp.id FROM store_products sp
    JOIN products p ON p.id = sm.product_id
    JOIN product_catalog c ON c.old_product_id = p.id
    WHERE sp.store_id = p.store_id AND sp.product_id = c.id
);
ALTER TABLE stock_movements ALTER COLUMN store_product_id SET NOT NULL;
ALTER TABLE stock_movements DROP COLUMN product_id;
CREATE INDEX idx_stock_movements_store_product ON stock_movements(store_product_id);

-- Point price_history at store_products.
ALTER TABLE price_history ADD COLUMN store_product_id BIGINT REFERENCES store_products(id) ON DELETE CASCADE;
UPDATE price_history ph SET store_product_id = (
    SELECT sp.id FROM store_products sp
    JOIN products p ON p.id = ph.product_id
    JOIN product_catalog c ON c.old_product_id = p.id
    WHERE sp.store_id = p.store_id AND sp.product_id = c.id
);
ALTER TABLE price_history ALTER COLUMN store_product_id SET NOT NULL;
ALTER TABLE price_history DROP COLUMN product_id;
CREATE INDEX idx_price_history_store_product ON price_history(store_product_id);

-- Remove temp column and drop old table.
ALTER TABLE product_catalog DROP COLUMN old_product_id;
DROP TABLE products;
