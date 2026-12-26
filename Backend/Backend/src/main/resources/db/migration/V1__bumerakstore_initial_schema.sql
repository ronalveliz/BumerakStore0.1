-- BumerakStore 0.1 - Esquema inicial consolidado (antiguas V1-V6 + LATAM)
-- SOLO para una base de datos MySQL VACÍA, antes del primer despliegue.
-- No ejecutar sobre una base que ya tenga migraciones Flyway aplicadas.
-- ISO 3166-1 alpha-2 para country_code e ISO 4217 para currency_code.
-- La aplicación debe validar país de entrega = país de tienda y moneda de producto = moneda de tienda.
-- Los campos NOT NULL requieren actualizar servicios/DTOs antes de crear registros.
-- No se insertan países/monedas por defecto ni se convierten precios.

-- Tabla de Usuarios
CREATE TABLE users (
                       id BIGINT AUTO_INCREMENT PRIMARY KEY,
                       email VARCHAR(255) NOT NULL UNIQUE,
                       password VARCHAR(255) NOT NULL,
                       nombre VARCHAR(255) NOT NULL,
                       rol VARCHAR(20) NOT NULL,
                       enabled BOOLEAN NOT NULL DEFAULT TRUE,
                       country_code CHAR(2) NULL
);

-- Tabla de Tiendas
CREATE TABLE stores (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        name VARCHAR(255) NOT NULL,
                        description VARCHAR(1000),
                        image_url VARCHAR(500),
                        status VARCHAR(30) NOT NULL DEFAULT 'PENDING_APPROVAL',
                        owner_id BIGINT NOT NULL,
                        country_code CHAR(2) NOT NULL,
                        currency_code CHAR(3) NOT NULL,
                        whatsapp_number VARCHAR(15) NULL,
                        payout_bank_name VARCHAR(100) NULL,
                        payout_account_holder VARCHAR(150) NULL,
                        payout_account_number VARCHAR(24) NULL,
                        payout_yape_number VARCHAR(9) NULL,
                        CONSTRAINT fk_store_owner FOREIGN KEY (owner_id) REFERENCES users(id)
);

-- Tabla de Empleados de Tienda (Relación N-N)
CREATE TABLE store_employees (
                                 id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                 store_id BIGINT NOT NULL,
                                 user_id BIGINT NOT NULL,
                                 position VARCHAR(100) NOT NULL,
                                 hired_at DATETIME NOT NULL,
                                 CONSTRAINT uq_store_employee UNIQUE (store_id, user_id),
                                 CONSTRAINT fk_emp_store FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE,
                                 CONSTRAINT fk_emp_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Tabla de Categorías
CREATE TABLE categories (
                            id BIGINT AUTO_INCREMENT PRIMARY KEY,
                            name VARCHAR(100) NOT NULL UNIQUE
);

-- Tabla de Productos
CREATE TABLE products (
                          id BIGINT AUTO_INCREMENT PRIMARY KEY,
                          name VARCHAR(255) NOT NULL,
                          description VARCHAR(1000),
                          image_url VARCHAR(500),
                          precio DECIMAL(12,2) NOT NULL CHECK (precio >= 0),
                          currency_code CHAR(3) NOT NULL,
                          stock INT NOT NULL CHECK (stock >= 0),
                          disponible BOOLEAN NOT NULL DEFAULT TRUE,
                          version BIGINT,
                          store_id BIGINT NOT NULL,
                          category_id BIGINT,
                          CONSTRAINT fk_product_store FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE,
                          CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL
);

-- Tabla de Carritos
CREATE TABLE shopping_carts (
                                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                user_id BIGINT NOT NULL UNIQUE,
                                CONSTRAINT fk_cart_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Tabla de Items del Carrito
CREATE TABLE cart_items (
                            id BIGINT AUTO_INCREMENT PRIMARY KEY,
                            cart_id BIGINT NOT NULL,
                            product_id BIGINT NOT NULL,
                            cantidad INT NOT NULL CHECK (cantidad > 0),
                            CONSTRAINT fk_cartitem_cart FOREIGN KEY (cart_id) REFERENCES shopping_carts(id) ON DELETE CASCADE,
                            CONSTRAINT fk_cartitem_product FOREIGN KEY (product_id) REFERENCES products(id)
);

-- Tabla de Pedidos
CREATE TABLE orders (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        user_id BIGINT,
                        guest_email VARCHAR(255),
                        store_id BIGINT NOT NULL,
                        status VARCHAR(20) NOT NULL,
                        total DECIMAL(12,2) NOT NULL,
                        created_at DATETIME NOT NULL,
                        currency_code CHAR(3) NOT NULL,
                        destination_country_code CHAR(2) NOT NULL,
                        guest_checkout_hash VARCHAR(64) NULL,
                        CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES users(id),
                        CONSTRAINT fk_order_store FOREIGN KEY (store_id) REFERENCES stores(id),
                        CONSTRAINT uq_guest_checkout_store UNIQUE (guest_checkout_hash, store_id),
                        CONSTRAINT chk_order_owner CHECK (
                            (user_id IS NOT NULL AND guest_email IS NULL)
                                OR (user_id IS NULL AND guest_email IS NOT NULL)
                            )
);

-- Tabla de Items del Pedido (Snapshot de precio)
CREATE TABLE order_items (
                             id BIGINT AUTO_INCREMENT PRIMARY KEY,
                             order_id BIGINT NOT NULL,
                             product_id BIGINT NOT NULL,
                             store_id BIGINT NOT NULL,
                             cantidad INT NOT NULL CHECK (cantidad > 0),
                             unit_price DECIMAL(12,2) NOT NULL,
                             subtotal DECIMAL(12,2) NOT NULL,
                             CONSTRAINT fk_orderitem_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
                             CONSTRAINT fk_orderitem_product FOREIGN KEY (product_id) REFERENCES products(id),
                             CONSTRAINT fk_orderitem_store FOREIGN KEY (store_id) REFERENCES stores(id)
);

-- Índices para rendimiento
CREATE INDEX idx_products_store ON products(store_id);
CREATE INDEX idx_orders_user ON orders(user_id);
CREATE INDEX idx_orders_store ON orders(store_id);
CREATE INDEX idx_store_employees_user ON store_employees(user_id);
CREATE INDEX idx_stores_country ON stores(country_code);
CREATE INDEX idx_orders_destination_country ON orders(destination_country_code);

-- WhatsApp: configuración, conversaciones, mensajes y casos (antigua V3)
CREATE TABLE whatsapp_store_config (
    store_id BIGINT PRIMARY KEY,
    phone_number_id VARCHAR(32) NOT NULL UNIQUE,
    FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE
);

CREATE TABLE whatsapp_conversations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    store_id BIGINT NOT NULL,
    contact VARCHAR(128) NOT NULL,
    last_message_at BIGINT NOT NULL,
    last_inbound_at BIGINT NOT NULL,
    UNIQUE (store_id, contact),
    INDEX (store_id, last_message_at),
    FOREIGN KEY (store_id) REFERENCES whatsapp_store_config(store_id) ON DELETE CASCADE
);

CREATE TABLE whatsapp_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    meta_id VARBINARY(512) NOT NULL,
    direction VARCHAR(3) NOT NULL,
    body TEXT NOT NULL,
    sent_at BIGINT NOT NULL,
    UNIQUE (conversation_id, meta_id),
    INDEX (conversation_id, sent_at, id),
    FOREIGN KEY (conversation_id) REFERENCES whatsapp_conversations(id) ON DELETE CASCADE
);

CREATE TABLE whatsapp_cases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    kind VARCHAR(10) NOT NULL,
    title VARCHAR(160) NOT NULL,
    details TEXT NOT NULL,
    status VARCHAR(12) NOT NULL,
    amount DECIMAL(12,2),
    INDEX (conversation_id, id),
    FOREIGN KEY (conversation_id) REFERENCES whatsapp_conversations(id) ON DELETE CASCADE
);

-- Pagos reales de invitados (antigua V6)
CREATE TABLE guest_real_payments (
    checkout_hash VARCHAR(64) PRIMARY KEY,
    reference VARCHAR(42) NOT NULL UNIQUE,
    provider_id VARCHAR(100) UNIQUE,
    redirect_url VARCHAR(2048),
    status VARCHAR(20) NOT NULL,
    amount DECIMAL(16,2) NOT NULL
);
