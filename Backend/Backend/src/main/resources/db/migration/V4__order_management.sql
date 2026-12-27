CREATE TABLE order_delivery (
    order_id BIGINT PRIMARY KEY,
    buyer_id BIGINT NOT NULL,
    request_key CHAR(36) NOT NULL,
    address VARCHAR(300) NOT NULL,
    phone VARCHAR(25) NOT NULL,
    UNIQUE KEY uq_checkout (buyer_id, request_key),
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
);

CREATE TABLE order_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    previous_status VARCHAR(20) NOT NULL,
    new_status VARCHAR(20) NOT NULL,
    actor_id BIGINT NOT NULL,
    payment_ref VARCHAR(100),
    changed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX ix_order_history(order_id,id),
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
);
