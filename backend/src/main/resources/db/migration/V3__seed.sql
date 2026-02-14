INSERT INTO stores (name, slug) VALUES
('Demo Store', 'demo-store'),
('Tech Mart', 'tech-mart');

INSERT INTO categories (store_id, name) VALUES
(1, 'Electronics'),
(1, 'Home'),
(2, 'Laptops'),
(2, 'Phones');

INSERT INTO products (store_id, category_id, name, description, price, stock, seller, restock_at) VALUES
(1, 1, 'Wireless Mouse', 'Ergonomic wireless mouse', 29.99, 50, 'Gadget Co', 10),
(1, 1, 'USB-C Hub', '7-in-1 hub', 45.00, 3, 'Gadget Co', 10),
(1, 2, 'Desk Lamp', 'LED desk lamp', 39.99, 0, NULL, 5),
(2, 3, 'Pro Laptop', '16GB RAM, 512GB SSD', 999.00, 12, 'Tech Seller', 5),
(2, 4, 'Smartphone X', 'Latest model', 699.00, 25, 'Tech Seller', 10);

-- Password is "password" (BCrypt); admin as OWNER for demo
INSERT INTO users (username, password, role) VALUES
('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'OWNER');
