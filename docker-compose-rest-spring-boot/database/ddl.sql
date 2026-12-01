
-- NEWGEN BANKING TRANSACTION SYSTEM
-- MySQL 8.0 / InnoDB
-- Fresh database setup only

CREATE DATABASE IF NOT EXISTS banking_db;
USE banking_db;

CREATE TABLE customer (
    customer_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) UNIQUE,
    phone VARCHAR(15) UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE account (
    account_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    customer_id BIGINT NOT NULL,
    account_number VARCHAR(255) NOT NULL UNIQUE,
    balance DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_account_customer
        FOREIGN KEY (customer_id)
        REFERENCES customer(customer_id),

    CONSTRAINT chk_account_balance
        CHECK (balance >= 0),

    INDEX idx_account_customer (customer_id)
) ENGINE=InnoDB;

CREATE TABLE bank_transaction (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    transaction_id VARCHAR(50) NOT NULL UNIQUE,
    transaction_type VARCHAR(255) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    source_account_id BIGINT,
    destination_account_id BIGINT,
    status VARCHAR(255) NOT NULL,
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_transaction_source
        FOREIGN KEY (source_account_id)
        REFERENCES account(account_id),

    CONSTRAINT fk_transaction_destination
        FOREIGN KEY (destination_account_id)
        REFERENCES account(account_id),

    CONSTRAINT chk_transaction_amount
        CHECK (amount > 0),

    INDEX idx_transaction_source (source_account_id),
    INDEX idx_transaction_destination (destination_account_id),
    INDEX idx_transaction_status (status),
    INDEX idx_transaction_created (created_at)
) ENGINE=InnoDB;

CREATE TABLE transaction_audit (
    audit_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    transaction_id VARCHAR(50) NOT NULL,
    event_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    thread_name VARCHAR(100),
    operation VARCHAR(30),
    result VARCHAR(20),
    duration_ms BIGINT,
    error_category VARCHAR(100),

    CONSTRAINT fk_audit_transaction
        FOREIGN KEY (transaction_id)
        REFERENCES bank_transaction(transaction_id),

    INDEX idx_audit_transaction (transaction_id)
) ENGINE=InnoDB;

CREATE TABLE failed_transaction (
    failure_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    transaction_id VARCHAR(50) NOT NULL UNIQUE,
    error_category VARCHAR(100) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    failed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_failed_transaction
        FOREIGN KEY (transaction_id)
        REFERENCES bank_transaction(transaction_id)
) ENGINE=InnoDB;
