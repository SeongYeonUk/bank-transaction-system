-- =====================================================
-- V3: Prevent zero or negative transaction amounts
-- =====================================================

ALTER TABLE bank_transactions
    ADD CONSTRAINT chk_transactions_amount_positive
    CHECK (amount > 0);