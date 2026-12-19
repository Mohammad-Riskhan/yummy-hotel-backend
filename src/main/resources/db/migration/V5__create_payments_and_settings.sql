ALTER TABLE orders
    ADD discount_type   VARCHAR(20)    NULL AFTER subtotal,
    ADD discount_value  DECIMAL(12, 2) NULL AFTER discount_type,
    ADD discount_amount DECIMAL(12, 2) NULL AFTER discount_value,
    ADD discount_reason VARCHAR(255)   NULL AFTER discount_amount,
    ADD paid_by         BIGINT         NULL AFTER created_at,
    ADD paid_at         DATETIME(6)    NULL AFTER paid_by,
    ADD refund_reason   VARCHAR(255)   NULL AFTER cancelled_at,
    ADD refund_method   VARCHAR(20)    NULL AFTER refund_reason,
    ADD refunded_by     BIGINT         NULL AFTER refund_method,
    ADD refunded_at     DATETIME(6)    NULL AFTER refunded_by,
    ADD INDEX ix_orders_paid_at (paid_at),
    ADD INDEX ix_orders_refunded_at (refunded_at),
    ADD CONSTRAINT fk_orders_paid_by FOREIGN KEY (paid_by) REFERENCES users (id),
    ADD CONSTRAINT fk_orders_refunded_by FOREIGN KEY (refunded_by) REFERENCES users (id);

ALTER TABLE order_line
    ADD discount_type   VARCHAR(20)    NULL AFTER quantity,
    ADD discount_value  DECIMAL(12, 2) NULL AFTER discount_type,
    ADD discount_amount DECIMAL(12, 2) NULL AFTER discount_value,
    ADD discount_reason VARCHAR(255)   NULL AFTER discount_amount;

-- amount is what counts toward the bill. For cash, change_given = cash_received - amount.
CREATE TABLE payment (
    id            BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id      BIGINT         NOT NULL,
    method        VARCHAR(20)    NOT NULL,
    amount        DECIMAL(12, 2) NOT NULL,
    cash_received DECIMAL(12, 2) NULL,
    change_given  DECIMAL(12, 2) NULL,
    reference_no  VARCHAR(50)    NULL,
    created_by    BIGINT         NOT NULL,
    created_at    DATETIME(6)    NOT NULL,
    CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_payment_created_by FOREIGN KEY (created_by) REFERENCES users (id)
);

-- A manager who acts alone is both requested_by and approved_by.
CREATE TABLE approval (
    id               BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id         BIGINT        NOT NULL,
    order_line_id    BIGINT        NULL,
    type             VARCHAR(20)   NOT NULL,
    approved_percent DECIMAL(5, 2) NULL,
    requested_by     BIGINT        NOT NULL,
    approved_by      BIGINT        NOT NULL,
    created_at       DATETIME(6)   NOT NULL,
    CONSTRAINT fk_approval_order FOREIGN KEY (order_id) REFERENCES orders (id),
    -- A new line with an approved discount can still be removed. The approval stays with the order.
    CONSTRAINT fk_approval_line FOREIGN KEY (order_line_id) REFERENCES order_line (id) ON DELETE SET NULL,
    CONSTRAINT fk_approval_requested_by FOREIGN KEY (requested_by) REFERENCES users (id),
    CONSTRAINT fk_approval_approved_by FOREIGN KEY (approved_by) REFERENCES users (id)
);

CREATE TABLE setting (
    setting_key   VARCHAR(50)  NOT NULL PRIMARY KEY,
    setting_value VARCHAR(255) NULL
);

INSERT INTO setting (setting_key, setting_value) VALUES
    ('RESTAURANT_NAME', 'Yummy Restaurant'),
    ('ADDRESS', NULL),
    ('PHONE', NULL),
    ('LOGO_PATH', NULL),
    ('BILL_FOOTER', 'Thank you! Come again.'),
    ('CASHIER_DISCOUNT_LIMIT', '5'),
    ('DELIVERY_CHARGE', '100.00'),
    ('PAPER_WIDTH', '80'),
    ('DAY_START_HOUR', '4');
