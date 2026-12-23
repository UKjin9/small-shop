-- shoppingmall 데이터베이스에서 실행
CREATE TABLE members (
    member_id BIGSERIAL PRIMARY KEY,
    login_id VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    name VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    role VARCHAR(10) NOT NULL CHECK (role IN ('BUYER', 'SELLER')),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE products (
    product_id BIGSERIAL PRIMARY KEY,
    seller_id BIGINT NOT NULL REFERENCES members(member_id),
    product_name VARCHAR(100) NOT NULL,
    description TEXT,
    price INTEGER NOT NULL CHECK (price > 0),
    stock INTEGER NOT NULL CHECK (stock >= 0),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE carts (
    cart_id BIGSERIAL PRIMARY KEY,
    member_id BIGINT NOT NULL REFERENCES members(member_id),
    product_id BIGINT NOT NULL REFERENCES products(product_id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    UNIQUE (member_id, product_id)
);

CREATE TABLE orders (
    order_id BIGSERIAL PRIMARY KEY,
    member_id BIGINT NOT NULL REFERENCES members(member_id),
    total_price INTEGER NOT NULL CHECK (total_price >= 0),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE order_items (
    order_item_id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(order_id),
    product_id BIGINT NOT NULL REFERENCES products(product_id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    price INTEGER NOT NULL CHECK (price > 0)
);

CREATE TABLE notifications (
    notification_id BIGSERIAL PRIMARY KEY,
    seller_id BIGINT NOT NULL REFERENCES members(member_id),
    order_item_id BIGINT NOT NULL UNIQUE REFERENCES order_items(order_item_id),
    message VARCHAR(255) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 판매자별 최신 목록과 주문별 상세 조회를 위한 인덱스
CREATE INDEX IF NOT EXISTS idx_products_seller_id ON products (seller_id, product_id DESC);
CREATE INDEX IF NOT EXISTS idx_notifications_seller_id ON notifications (seller_id, notification_id DESC);
CREATE INDEX IF NOT EXISTS idx_orders_member_id ON orders (member_id);
CREATE INDEX IF NOT EXISTS idx_order_items_order_id ON order_items (order_id);
