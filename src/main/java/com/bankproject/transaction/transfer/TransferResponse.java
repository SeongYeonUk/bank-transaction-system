package com.bankproject.transaction.transfer;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransferResponse(
        Long transactionId,
        String fromAccountNumber,
        String toAccountNumber,
        BigDecimal amount,
        BigDecimal fromAccountBalance,
        BigDecimal toAccountBalance,
        LocalDateTime transferredAt,
        boolean duplicate
) {
}