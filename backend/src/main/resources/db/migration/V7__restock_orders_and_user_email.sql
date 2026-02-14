-- Optional email for users (for restock/low-stock/delayed notifications)
ALTER TABLE users ADD COLUMN email VARCHAR(255);

-- Restock orders: admin or store owner places an order, tracks status
CREATE TABLE restock_orders (
    id                    BIGSERIAL PRIMARY KEY,
    store_id              BIGINT NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    status                VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    expected_delivery_at  TIMESTAMPTZ,
    delivered_at          TIMESTAMPTZ,
    notes                 TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by_id         BIGINT REFERENCES users(id) ON DELETE SET NULL,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_restock_order_status CHECK (status IN ('PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED'))
);
CREATE INDEX idx_restock_orders_store ON restock_orders(store_id);
CREATE INDEX idx_restock_orders_status ON restock_orders(status);
CREATE INDEX idx_restock_orders_expected ON restock_orders(expected_delivery_at);

-- Line items: which products and quantities
CREATE TABLE restock_order_lines (
    id                BIGSERIAL PRIMARY KEY,
    restock_order_id  BIGINT NOT NULL REFERENCES restock_orders(id) ON DELETE CASCADE,
    store_product_id  BIGINT NOT NULL REFERENCES store_products(id) ON DELETE CASCADE,
    quantity          INT NOT NULL CHECK (quantity > 0),
    received_quantity INT NOT NULL DEFAULT 0 CHECK (received_quantity >= 0),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (restock_order_id, store_product_id)
);
CREATE INDEX idx_restock_order_lines_order ON restock_order_lines(restock_order_id);
