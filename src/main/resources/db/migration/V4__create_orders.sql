CREATE TABLE dining_table (
    id     BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name   VARCHAR(50) NOT NULL,
    seats  INT         NOT NULL,
    active BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_dining_table_name UNIQUE (name)
);

-- The last order number used on each day.
CREATE TABLE order_number (
    business_date DATE NOT NULL PRIMARY KEY,
    last_number   INT  NOT NULL
);

CREATE TABLE orders (
    id               BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_no         VARCHAR(20)    NOT NULL,
    type             VARCHAR(20)    NOT NULL,
    status           VARCHAR(20)    NOT NULL,
    table_id         BIGINT         NULL,
    customer_name    VARCHAR(100)   NULL,
    customer_phone   VARCHAR(30)    NULL,
    customer_address VARCHAR(255)   NULL,
    delivery_status  VARCHAR(20)    NULL,
    subtotal         DECIMAL(12, 2) NOT NULL DEFAULT 0,
    delivery_charge  DECIMAL(12, 2) NOT NULL DEFAULT 0,
    total            DECIMAL(12, 2) NOT NULL DEFAULT 0,
    created_by       BIGINT         NOT NULL,
    created_at       DATETIME(6)    NOT NULL,
    cancel_reason    VARCHAR(255)   NULL,
    cancelled_by     BIGINT         NULL,
    cancelled_at     DATETIME(6)    NULL,
    version          BIGINT         NOT NULL DEFAULT 0,
    -- Filled only while the order is open, so the database itself allows one open order per table.
    open_table_id    BIGINT GENERATED ALWAYS AS (CASE WHEN status = 'OPEN' THEN table_id END) VIRTUAL,
    CONSTRAINT uk_orders_order_no UNIQUE (order_no),
    CONSTRAINT uk_orders_open_table UNIQUE (open_table_id),
    INDEX ix_orders_status (status),
    INDEX ix_orders_created_at (created_at),
    CONSTRAINT fk_orders_table FOREIGN KEY (table_id) REFERENCES dining_table (id),
    CONSTRAINT fk_orders_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_orders_cancelled_by FOREIGN KEY (cancelled_by) REFERENCES users (id)
);

-- item_name and unit_price are copies, so later menu changes do not alter old orders.
CREATE TABLE order_line (
    id           BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id     BIGINT         NOT NULL,
    menu_item_id BIGINT         NOT NULL,
    item_name    VARCHAR(100)   NOT NULL,
    unit_price   DECIMAL(12, 2) NOT NULL,
    quantity     INT            NOT NULL,
    line_net     DECIMAL(12, 2) NOT NULL,
    line_cost    DECIMAL(12, 2) NULL,
    note         VARCHAR(255)   NULL,
    status       VARCHAR(20)    NOT NULL,
    sent_at      DATETIME(6)    NULL,
    void_reason  VARCHAR(255)   NULL,
    prepared     BOOLEAN        NULL,
    voided_by    BIGINT         NULL,
    voided_at    DATETIME(6)    NULL,
    CONSTRAINT fk_order_line_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_order_line_item FOREIGN KEY (menu_item_id) REFERENCES menu_item (id),
    CONSTRAINT fk_order_line_voided_by FOREIGN KEY (voided_by) REFERENCES users (id)
);

-- What a sent line really used, so a void returns the right amount after a recipe change.
CREATE TABLE order_line_ingredient (
    id            BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_line_id BIGINT         NOT NULL,
    ingredient_id BIGINT         NOT NULL,
    quantity      DECIMAL(12, 3) NOT NULL,
    unit_cost     DECIMAL(14, 6) NOT NULL,
    CONSTRAINT fk_line_ingredient_line FOREIGN KEY (order_line_id) REFERENCES order_line (id),
    CONSTRAINT fk_line_ingredient_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredient (id)
);

-- Order number plus the reason typed for a void.
ALTER TABLE stock_movement MODIFY reason VARCHAR(300) NULL;
