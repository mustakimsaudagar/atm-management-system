CREATE TABLE customers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    mobile_number VARCHAR(16) NOT NULL,
    address VARCHAR(500) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_customers_email UNIQUE (email),
    CONSTRAINT uk_customers_mobile UNIQUE (mobile_number)
) ENGINE=InnoDB;

CREATE TABLE accounts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    customer_id BIGINT NOT NULL,
    account_number VARCHAR(12) NOT NULL,
    pin_hash VARCHAR(100) NOT NULL,
    account_type VARCHAR(16) NOT NULL,
    account_status VARCHAR(16) NOT NULL,
    balance DECIMAL(19, 2) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_accounts_customer UNIQUE (customer_id),
    CONSTRAINT uk_accounts_number UNIQUE (account_number),
    CONSTRAINT fk_accounts_customer FOREIGN KEY (customer_id) REFERENCES customers (id)
) ENGINE=InnoDB;

CREATE TABLE transactions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    account_id BIGINT NOT NULL,
    type VARCHAR(16) NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    transaction_date DATETIME(6) NOT NULL,
    reference_number VARCHAR(36) NOT NULL,
    description VARCHAR(255) NOT NULL,
    status VARCHAR(16) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_transactions_account_date (account_id, transaction_date),
    INDEX idx_transactions_reference (reference_number),
    CONSTRAINT fk_transactions_account FOREIGN KEY (account_id) REFERENCES accounts (id)
) ENGINE=InnoDB;

CREATE TABLE admins (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(80) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    active BIT NOT NULL DEFAULT b'1',
    PRIMARY KEY (id),
    CONSTRAINT uk_admins_username UNIQUE (username)
) ENGINE=InnoDB;