-- Restaurant POS - PostgreSQL schema
-- Ejecutar como superusuario o usuario con permisos de creación

CREATE DATABASE restaurant_pos;

\c restaurant_pos

CREATE TABLE IF NOT EXISTS products (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    category        VARCHAR(100),
    price           NUMERIC(12,2) NOT NULL DEFAULT 0,
    cost            NUMERIC(12,2) DEFAULT 0,
    stock           INTEGER NOT NULL DEFAULT 0,
    min_stock       INTEGER NOT NULL DEFAULT 0,
    print_target    VARCHAR(50) NOT NULL DEFAULT 'KITCHEN',  -- KITCHEN, BAR, CASHIER
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS printers (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    ip              VARCHAR(45) NOT NULL,
    port            INTEGER NOT NULL DEFAULT 9100,
    role            VARCHAR(50) NOT NULL,  -- KITCHEN, BAR, CASHIER
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS orders (
    id              BIGSERIAL PRIMARY KEY,
    order_number    VARCHAR(50) UNIQUE NOT NULL,
    source          VARCHAR(50) NOT NULL DEFAULT 'PHONE',  -- PHONE, POS, TABLET, WEB
    table_number    VARCHAR(20),
    status          VARCHAR(30) NOT NULL DEFAULT 'RECEIVED', -- RECEIVED, PRINTING, DONE, CANCELLED
    total           NUMERIC(12,2) NOT NULL DEFAULT 0,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS order_items (
    id              BIGSERIAL PRIMARY KEY,
    order_id        BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id      BIGINT NOT NULL REFERENCES products(id),
    quantity        INTEGER NOT NULL,
    unit_price      NUMERIC(12,2) NOT NULL,
    notes           VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS suppliers (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    contact         VARCHAR(200),
    phone           VARCHAR(50),
    email           VARCHAR(100),
    notes           TEXT,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS creditors (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    amount          NUMERIC(12,2) NOT NULL,
    due_date        DATE,
    paid            BOOLEAN NOT NULL DEFAULT FALSE,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS cash_movements (
    id              BIGSERIAL PRIMARY KEY,
    type            VARCHAR(20) NOT NULL,  -- INCOME, EXPENSE
    amount          NUMERIC(12,2) NOT NULL,
    description     VARCHAR(300),
    category        VARCHAR(100),
    movement_date   DATE NOT NULL DEFAULT CURRENT_DATE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS stock_movements (
    id              BIGSERIAL PRIMARY KEY,
    product_id      BIGINT NOT NULL REFERENCES products(id),
    quantity_change INTEGER NOT NULL,
    reason          VARCHAR(100),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Índices útiles
CREATE INDEX IF NOT EXISTS idx_orders_created_at ON orders(created_at);
CREATE INDEX IF NOT EXISTS idx_order_items_order_id ON order_items(order_id);
CREATE INDEX IF NOT EXISTS idx_products_print_target ON products(print_target);
CREATE INDEX IF NOT EXISTS idx_cash_movements_date ON cash_movements(movement_date);
CREATE INDEX IF NOT EXISTS idx_printers_role ON printers(role);

-- Datos de ejemplo (opcional)
INSERT INTO products (name, category, price, cost, stock, min_stock, print_target) VALUES
('Hambúrguer Clássico', 'Lanches', 28.90, 12.00, 50, 10, 'KITCHEN'),
('Batata Frita', 'Acompanhamentos', 18.00, 6.00, 40, 8, 'KITCHEN'),
('Refrigerante Lata', 'Bebidas', 8.00, 3.50, 100, 20, 'BAR'),
('Suco Natural', 'Bebidas', 12.00, 4.00, 30, 5, 'BAR'),
('Pizza Margherita', 'Pizzas', 45.00, 18.00, 20, 5, 'KITCHEN')
ON CONFLICT DO NOTHING;

INSERT INTO printers (name, ip, port, role, active) VALUES
('Cozinha Principal', '192.168.1.100', 9100, 'KITCHEN', true),
('Bar', '192.168.1.101', 9100, 'BAR', true),
('Caixa', '192.168.1.102', 9100, 'CASHIER', true)
ON CONFLICT DO NOTHING;
