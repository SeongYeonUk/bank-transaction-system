package com.bankproject.transaction.transfer;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TransferRequest(

        @NotBlank(message = "출금 계좌번호는 필수입니다.")
        String fromAccountNumber,

        @NotBlank(message = "입금 계좌번호는 필수입니다.")
        String toAccountNumber,

        @NotNull(message = "이체 금액은 필수입니다.")
        @DecimalMin(
                value = "1",
                message = "이체 금액은 1원 이상이어야 합니다."
        )
        BigDecimal amount

) {
}