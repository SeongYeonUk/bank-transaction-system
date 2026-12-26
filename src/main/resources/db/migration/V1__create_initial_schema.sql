-- =====================================================
-- V1: Create initial banking transaction schema
-- =====================================================

-- 1. Accounts
CREATE TABLE accounts (
    id BIGINT NOT NULL AUTO_INCREMENT,

    account_number VARCHAR(20) NOT NULL,

    balance DECIMAL(19, 2) NOT NULL,

    created_at DATETIME(6) NOT NULL,

    owner_name VARCHAR(50) NOT NULL,

    PRIMARY KEY (id),

    UNIQUE KEY UK6kplolsdtr3slnvx97xsy2kc8
        (account_number)

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;


-- 2. Bank transactions
CREATE TABLE bank_transactions (
    id BIGINT NOT NULL AUTO_INCREMENT,

    amount DECIMAL(19, 2) NOT NULL,

    created_at DATETIME(6) NOT NULL,

    from_account_number VARCHAR(20) DEFAULT NULL,

    status ENUM(
        'FAILED',
        'SUCCESS'
    ) NOT NULL,

    to_account_number VARCHAR(20) DEFAULT NULL,

    type ENUM(
        'DEPOSIT',
        'TRANSFER',
        'WITHDRAWAL'
    ) NOT NULL,

    from_balance_after DECIMAL(19, 2) DEFAULT NULL,

    idempotency_key VARCHAR(64) DEFAULT NULL,

    to_balance_after DECIMAL(19, 2) DEFAULT NULL,

    PRIMARY KEY (id),

    UNIQUE KEY UK7h07cy6majkwgfwtd24d3kme8
        (idempotency_key)

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;