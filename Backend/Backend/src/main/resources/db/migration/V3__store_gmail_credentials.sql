CREATE TABLE store_gmail_credentials (
    store_id BIGINT PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    encrypted_password VARCHAR(128) NOT NULL,
    FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE
);
