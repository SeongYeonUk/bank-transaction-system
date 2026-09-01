package com.bankproject.transaction.account;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class AccountTest {

    @Test
    @DisplayName("계좌에 입금하면 잔액이 증가한다")
    void deposit() {

        Account account = new Account(
                "1000000001",
                "테스트사용자"
        );

        account.deposit(
                BigDecimal.valueOf(100000)
        );

        assertEquals(
                0,
                BigDecimal.valueOf(100000)
                        .compareTo(account.getBalance())
        );
    }

    @Test
    @DisplayName("계좌에서 출금하면 잔액이 감소한다")
    void withdraw() {

        Account account = new Account(
                "1000000001",
                "테스트사용자"
        );

        account.deposit(
                BigDecimal.valueOf(100000)
        );

        account.withdraw(
                BigDecimal.valueOf(30000)
        );

        assertEquals(
                0,
                BigDecimal.valueOf(70000)
                        .compareTo(account.getBalance())
        );
    }

    @Test
    @DisplayName("잔액보다 많은 금액을 출금하면 예외가 발생한다")
    void withdrawInsufficientBalance() {

        Account account = new Account(
                "1000000001",
                "테스트사용자"
        );

        account.deposit(
                BigDecimal.valueOf(100000)
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> account.withdraw(
                                BigDecimal.valueOf(150000)
                        )
                );

        assertEquals(
                "잔액이 부족합니다.",
                exception.getMessage()
        );
    }

    @Test
    @DisplayName("0원 이하의 거래는 허용하지 않는다")
    void rejectZeroAmount() {

        Account account = new Account(
                "1000000001",
                "테스트사용자"
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> account.deposit(
                                BigDecimal.ZERO
                        )
                );

        assertEquals(
                "거래 금액은 0보다 커야 합니다.",
                exception.getMessage()
        );
    }
}