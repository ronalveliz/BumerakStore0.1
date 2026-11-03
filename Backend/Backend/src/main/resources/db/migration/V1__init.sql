-- Tabla de Usuarios
CREATE TABLE users (
                       id BIGINT AUTO_INCREMENT PRIMARY KEY,
                       email VARCHAR(255) NOT NULL UNIQUE,
                       password VARCHAR(255) NOT NULL,
                       nombre VARCHAR(255) NOT NULL,
                       rol VARCHAR(20) NOT NULL,
                       enabled BOOLEAN NOT NULL DEFAULT TRUE
);

-- Tabla de Tiendas
CREATE TABLE stores (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        name VARCHAR(255) NOT NULL,
                        description VARCHAR(1000),
                        image_url VARCHAR(500),
                        status VARCHAR(30) NOT NULL DEFAULT 'PENDING_APPROVAL',
                        owner_id BIGINT NOT NULL,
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
-- Tabla de Productos
CREATE TABLE products (
                          id BIGINT AUTO_INCREMENT PRIMARY KEY,
                          name VARCHAR(255) NOT NULL,
                          description VARCHAR(1000),
                          image_url VARCHAR(500),  -- <-- AQUÍ ESTABA EL ERROR (faltaba el tipo y la coma)
                          precio DECIMAL(12,2) NOT NULL CHECK (precio >= 0),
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
                        CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES users(id),
                        CONSTRAINT fk_order_store FOREIGN KEY (store_id) REFERENCES stores(id),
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