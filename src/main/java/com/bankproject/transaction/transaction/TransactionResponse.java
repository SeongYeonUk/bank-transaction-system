package com.bankproject.transaction.transaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import java.util.Optional;

public record TransactionResponse(
        Long id,
        TransactionType type,
        String fromAccountNumber,
        String toAccountNumber,
        BigDecimal amount,
        TransactionStatus status,
        LocalDateTime createdAt
) {

    public static TransactionResponse from(BankTransaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getType(),
                transaction.getFromAccountNumber(),
                transaction.getToAccountNumber(),
                transaction.getAmount(),
                transaction.getStatus(),
                transaction.getCreatedAt()
        );
    }
}
