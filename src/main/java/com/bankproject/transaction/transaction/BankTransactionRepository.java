package com.bankproject.transaction.transaction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BankTransactionRepository
        extends JpaRepository<BankTransaction, Long> {

    List<BankTransaction> findByFromAccountNumberOrToAccountNumberOrderByCreatedAtDesc(
            String fromAccountNumber,
            String toAccountNumber
    );

    Optional<BankTransaction> findByIdempotencyKey(String idempotencyKey);
}