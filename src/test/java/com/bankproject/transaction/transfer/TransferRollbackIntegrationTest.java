package com.bankproject.transaction.transfer;

import com.bankproject.transaction.account.Account;
import com.bankproject.transaction.account.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

import com.bankproject.transaction.transaction.BankTransaction;
import com.bankproject.transaction.transaction.BankTransactionRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class TransferRollbackIntegrationTest {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransferService transferService;

    @BeforeEach
    void setUp() {

        accountRepository.deleteAll();

        Account fromAccount =
                new Account("9000000001", "출금테스트");

        Account toAccount =
                new Account("9000000002", "입금테스트");

        fromAccount.deposit(
                BigDecimal.valueOf(100000)
        );

        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);
        accountRepository.flush();
    }

    @Test
    @DisplayName("거래내역 저장 중 예외가 발생하면 계좌이체 전체가 롤백된다")
    void rollbackAfterFlush() {

        when(bankTransactionRepository
                .findByIdempotencyKey("rollback-test-001"))
                .thenReturn(Optional.empty());

        when(bankTransactionRepository
                .save(any(BankTransaction.class)))
                .thenAnswer(invocation -> {

                    // 계좌 UPDATE SQL을 DB에 먼저 반영
                    accountRepository.flush();

                    // 이후 강제 장애 발생
                    throw new RuntimeException(
                            "강제 거래 저장 실패"
                    );
                });

        TransferRequest request =
                new TransferRequest(
                        "9000000001",
                        "9000000002",
                        BigDecimal.valueOf(30000)
                );

        assertThrows(
                RuntimeException.class,
                () -> transferService.transfer(
                        request,
                        "rollback-test-001"
                )
        );

        Account fromAccount =
                accountRepository
                        .findByAccountNumber("9000000001")
                        .orElseThrow();

        Account toAccount =
                accountRepository
                        .findByAccountNumber("9000000002")
                        .orElseThrow();

        assertEquals(
                0,
                BigDecimal.valueOf(100000)
                        .compareTo(fromAccount.getBalance())
        );

        assertEquals(
                0,
                BigDecimal.ZERO
                        .compareTo(toAccount.getBalance())
        );
    }

    @MockitoBean
    private BankTransactionRepository bankTransactionRepository;
}