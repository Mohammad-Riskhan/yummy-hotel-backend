CREATE TABLE supplier (
    id     BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name   VARCHAR(100) NOT NULL,
    phone  VARCHAR(30)  NULL,
    active BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_supplier_name UNIQUE (name)
);

CREATE TABLE purchase (
    id            BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    supplier_id   BIGINT         NOT NULL,
    invoice_no    VARCHAR(50)    NULL,
    purchase_date DATE           NOT NULL,
    total_cost    DECIMAL(12, 2) NOT NULL,
    created_by    BIGINT         NOT NULL,
    created_at    DATETIME(6)    NOT NULL,
    INDEX ix_purchase_date (purchase_date),
    CONSTRAINT fk_purchase_supplier FOREIGN KEY (supplier_id) REFERENCES supplier (id),
    CONSTRAINT fk_purchase_user FOREIGN KEY (created_by) REFERENCES users (id)
);

CREATE TABLE purchase_line (
    id            BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    purchase_id   BIGINT         NOT NULL,
    ingredient_id BIGINT         NOT NULL,
    quantity      DECIMAL(12, 3) NOT NULL,
    total_cost    DECIMAL(12, 2) NOT NULL,
    CONSTRAINT uk_purchase_line UNIQUE (purchase_id, ingredient_id),
    CONSTRAINT fk_purchase_line_purchase FOREIGN KEY (purchase_id) REFERENCES purchase (id),
    CONSTRAINT fk_purchase_line_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredient (id)
);

-- One row for every stock change. Rows are never edited or deleted.
CREATE TABLE stock_movement (
    id              BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    ingredient_id   BIGINT         NOT NULL,
    type            VARCHAR(20)    NOT NULL,
    quantity_change DECIMAL(12, 3) NOT NULL,
    quantity_after  DECIMAL(12, 3) NOT NULL,
    unit_cost       DECIMAL(14, 6) NOT NULL,
    reference_type  VARCHAR(20)    NULL,
    reference_id    BIGINT         NULL,
    reason          VARCHAR(255)   NULL,
    user_id         BIGINT         NOT NULL,
    created_at      DATETIME(6)    NOT NULL,
    INDEX ix_stock_movement_ingredient (ingredient_id, created_at),
    CONSTRAINT fk_stock_movement_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredient (id),
    CONSTRAINT fk_stock_movement_user FOREIGN KEY (user_id) REFERENCES users (id)
);
