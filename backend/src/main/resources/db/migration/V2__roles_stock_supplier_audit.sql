-- Roles: Owner, Manager, Viewer (one role per user)
ALTER TABLE users ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'VIEWER';
ALTER TABLE users ADD CONSTRAINT chk_user_role CHECK (role IN ('OWNER', 'MANAGER', 'VIEWER'));

-- Supplier & cost & lead time on products
ALTER TABLE products ADD COLUMN supplier VARCHAR(255);
ALTER TABLE products ADD COLUMN cost_price DECIMAL(12, 2) CHECK (cost_price IS NULL OR cost_price >= 0);
ALTER TABLE products ADD COLUMN lead_time_days INT CHECK (lead_time_days IS NULL OR lead_time_days >= 0);

-- Soft delete: archive instead of hard delete
ALTER TABLE products ADD COLUMN archived_at TIMESTAMPTZ;

-- Stock movement audit (sale, return, damage, correction, restock)
CREATE TABLE stock_movements (
    id              BIGSERIAL PRIMARY KEY,
    product_id      BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    quantity_delta  INT NOT NULL,
    reason          VARCHAR(50) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by_id   BIGINT REFERENCES users(id)
);
CREATE INDEX idx_stock_movements_product ON stock_movements(product_id);
CREATE INDEX idx_stock_movements_created ON stock_movements(created_at DESC);
ALTER TABLE stock_movements ADD CONSTRAINT chk_stock_reason CHECK (reason IN ('SALE', 'RETURN', 'DAMAGE', 'CORRECTION', 'RESTOCK'));

-- Price history (our price + market price for trend & alerts)
CREATE TABLE price_history (
    id           BIGSERIAL PRIMARY KEY,
    product_id   BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    our_price    DECIMAL(12, 2) NOT NULL,
    market_price DECIMAL(12, 2),
    recorded_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_price_history_product ON price_history(product_id);
CREATE INDEX idx_price_history_recorded ON price_history(recorded_at DESC);

-- In-app notifications
CREATE TABLE notifications (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type       VARCHAR(50) NOT NULL,
    title      VARCHAR(255) NOT NULL,
    body       TEXT,
    read_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_notifications_user_unread ON notifications(user_id, read_at);

-- Set existing admin to OWNER
UPDATE users SET role = 'OWNER' WHERE username = 'admin';
