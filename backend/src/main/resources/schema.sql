CREATE TABLE IF NOT EXISTS recipes (
 id VARCHAR(32) PRIMARY KEY, name VARCHAR(60) NOT NULL, english_name VARCHAR(60) NOT NULL,
 description VARCHAR(200) NOT NULL, base_price INT NOT NULL, available BOOLEAN NOT NULL,
 iced_allowed BOOLEAN NOT NULL, version INT NOT NULL, monthly_sales INT NOT NULL, color VARCHAR(16) NOT NULL
);
CREATE TABLE IF NOT EXISTS recipe_options (
 id VARCHAR(32) PRIMARY KEY, category VARCHAR(20) NOT NULL, label VARCHAR(60) NOT NULL,
 description VARCHAR(100) NOT NULL, price INT NOT NULL, sort_order INT NOT NULL
);
CREATE TABLE IF NOT EXISTS coffee_orders (
 order_no VARCHAR(32) PRIMARY KEY, client_id VARCHAR(36) NOT NULL, idem_key VARCHAR(64) NOT NULL,
 draft_hash VARCHAR(64) NOT NULL, snapshot TEXT NOT NULL, total_fee INT NOT NULL, quantity INT NOT NULL,
 state VARCHAR(32) NOT NULL, message VARCHAR(240) NOT NULL, created_at BIGINT NOT NULL, expires_at BIGINT NOT NULL,
 updated_at BIGINT NOT NULL, paid_at BIGINT, pickup VARCHAR(8) NOT NULL,
 CONSTRAINT uq_order_idem UNIQUE(client_id, idem_key)
);
CREATE TABLE IF NOT EXISTS payment_attempts (
 pay_no VARCHAR(32) PRIMARY KEY, order_no VARCHAR(32) NOT NULL, attempt_no INT NOT NULL,
 request_fee INT NOT NULL, state VARCHAR(32) NOT NULL, transaction_id VARCHAR(64),
 error_code VARCHAR(64) NOT NULL, created_at BIGINT NOT NULL, updated_at BIGINT NOT NULL,
 next_check_at BIGINT NOT NULL, cancel_requested BOOLEAN NOT NULL,
 CONSTRAINT uq_payment_attempt UNIQUE(order_no, attempt_no),
 CONSTRAINT uq_payment_transaction UNIQUE(transaction_id),
 CONSTRAINT fk_payment_order FOREIGN KEY(order_no) REFERENCES coffee_orders(order_no)
);
CREATE TABLE IF NOT EXISTS device_tasks (
 order_no VARCHAR(32) PRIMARY KEY, state VARCHAR(32) NOT NULL, attempts INT NOT NULL,
 started_at BIGINT, next_run_at BIGINT NOT NULL, updated_at BIGINT NOT NULL,
 CONSTRAINT fk_device_order FOREIGN KEY(order_no) REFERENCES coffee_orders(order_no)
);
