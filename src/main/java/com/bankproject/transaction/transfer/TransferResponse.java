package com.bankproject.transaction.transfer;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransferResponse(
        String fromAccountNumber,
        String toAccountNumber,
        BigDecimal amount,
        BigDecimal fromAccountBalance,
        BigDecimal toAccountBalance,
        LocalDateTime transferredAt
) {
}