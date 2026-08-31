package com.bankproject.transaction.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AccountCreateRequest(

        @NotBlank(message = "계좌번호는 필수입니다.")
        @Size(max = 20, message = "계좌번호는 20자를 초과할 수 없습니다.")
        String accountNumber,

        @NotBlank(message = "예금주명은 필수입니다.")
        @Size(max = 50, message = "예금주명은 50자를 초과할 수 없습니다.")
        String ownerName

) {
}