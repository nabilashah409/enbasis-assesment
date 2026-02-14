-- Store market prices by category (refreshed daily from PricesAPI) so restock report is fast.
CREATE TABLE category_market_price (
    category_name VARCHAR(100) PRIMARY KEY,
    price         DECIMAL(12, 2) NOT NULL CHECK (price >= 0),
    currency      VARCHAR(3) NOT NULL DEFAULT 'USD',
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_category_market_price_updated ON category_market_price(updated_at DESC);
