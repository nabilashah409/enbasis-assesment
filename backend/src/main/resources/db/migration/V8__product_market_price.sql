-- Market price per product (from PricesAPI search by product name). Compare our price to what others sell the same product for.
CREATE TABLE product_market_price (
    product_id  BIGINT PRIMARY KEY REFERENCES product_catalog(id) ON DELETE CASCADE,
    price       DECIMAL(12, 2) NOT NULL CHECK (price >= 0),
    currency    VARCHAR(3) NOT NULL DEFAULT 'USD',
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_product_market_price_updated ON product_market_price(updated_at DESC);
