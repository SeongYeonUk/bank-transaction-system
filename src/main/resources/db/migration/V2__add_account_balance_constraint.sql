-- =====================================================
-- V2: Prevent negative account balances
-- =====================================================

ALTER TABLE accounts
    ADD CONSTRAINT chk_accounts_balance_non_negative
    CHECK (balance >= 0);