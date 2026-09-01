package com.bankproject.transaction.transfer;

import com.bankproject.transaction.account.Account;
import com.bankproject.transaction.account.AccountRepository;
import com.bankproject.transaction.transaction.BankTransaction;
import com.bankproject.transaction.transaction.BankTransactionRepository;
import com.bankproject.transaction.transaction.TransactionStatus;
import com.bankproject.transaction.transaction.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private BankTransactionRepository bankTransactionRepository;

    private TransferService transferService;

    @BeforeEach
    void setUp() {
        transferService = new TransferService(
                accountRepository,
                bankTransactionRepository
        );
    }

    @Test
    @DisplayName("정상 이체 시 출금계좌와 입금계좌의 잔액이 변경된다")
    void transferSuccess() {

        Account fromAccount =
                new Account("1000000001", "홍길동");

        Account toAccount =
                new Account("1000000003", "박영희");

        fromAccount.deposit(
                BigDecimal.valueOf(100000)
        );

        when(bankTransactionRepository
                .findByIdempotencyKey("transfer-test-001"))
                .thenReturn(Optional.empty());

        when(accountRepository
                .findByAccountNumberWithLock("1000000001"))
                .thenReturn(Optional.of(fromAccount));

        when(accountRepository
                .findByAccountNumberWithLock("1000000003"))
                .thenReturn(Optional.of(toAccount));

        when(bankTransactionRepository.save(any(BankTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransferRequest request =
                new TransferRequest(
                        "1000000001",
                        "1000000003",
                        BigDecimal.valueOf(30000)
                );

        TransferResponse response =
                transferService.transfer(
                        request,
                        "transfer-test-001"
                );

        assertEquals(
                0,
                BigDecimal.valueOf(70000)
                        .compareTo(fromAccount.getBalance())
        );

        assertEquals(
                0,
                BigDecimal.valueOf(30000)
                        .compareTo(toAccount.getBalance())
        );

        assertFalse(response.duplicate());

        verify(bankTransactionRepository, times(1))
                .save(any(BankTransaction.class));
    }

    @Test
    @DisplayName("잔액보다 큰 금액을 이체하면 예외가 발생한다")
    void transferInsufficientBalance() {

        Account fromAccount =
                new Account("1000000001", "홍길동");

        Account toAccount =
                new Account("1000000003", "박영희");

        fromAccount.deposit(
                BigDecimal.valueOf(10000)
        );

        when(bankTransactionRepository
                .findByIdempotencyKey("transfer-test-002"))
                .thenReturn(Optional.empty());

        when(accountRepository
                .findByAccountNumberWithLock("1000000001"))
                .thenReturn(Optional.of(fromAccount));

        when(accountRepository
                .findByAccountNumberWithLock("1000000003"))
                .thenReturn(Optional.of(toAccount));

        TransferRequest request =
                new TransferRequest(
                        "1000000001",
                        "1000000003",
                        BigDecimal.valueOf(50000)
                );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> transferService.transfer(
                                request,
                                "transfer-test-002"
                        )
                );

        assertEquals(
                "잔액이 부족합니다.",
                exception.getMessage()
        );

        verify(bankTransactionRepository, never())
                .save(any(BankTransaction.class));
    }

    @Test
    @DisplayName("같은 계좌로 이체할 수 없다")
    void rejectSameAccountTransfer() {

        when(bankTransactionRepository
                .findByIdempotencyKey("transfer-test-003"))
                .thenReturn(Optional.empty());

        TransferRequest request =
                new TransferRequest(
                        "1000000001",
                        "1000000001",
                        BigDecimal.valueOf(10000)
                );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> transferService.transfer(
                                request,
                                "transfer-test-003"
                        )
                );

        assertEquals(
                "출금 계좌와 입금 계좌는 같을 수 없습니다.",
                exception.getMessage()
        );

        verifyNoInteractions(accountRepository);
    }

    @Test
    @DisplayName("동일 Idempotency Key 재요청은 거래를 다시 수행하지 않는다")
    void duplicateTransfer() {

        BankTransaction existingTransaction =
                new BankTransaction(
                        TransactionType.TRANSFER,
                        "1000000001",
                        "1000000003",
                        BigDecimal.valueOf(50000),
                        TransactionStatus.SUCCESS,
                        "transfer-test-004",
                        BigDecimal.valueOf(600000),
                        BigDecimal.valueOf(1150000)
                );

        when(bankTransactionRepository
                .findByIdempotencyKey("transfer-test-004"))
                .thenReturn(Optional.of(existingTransaction));

        TransferRequest request =
                new TransferRequest(
                        "1000000001",
                        "1000000003",
                        BigDecimal.valueOf(50000)
                );

        TransferResponse response =
                transferService.transfer(
                        request,
                        "transfer-test-004"
                );

        assertTrue(response.duplicate());

        assertEquals(
                0,
                BigDecimal.valueOf(600000)
                        .compareTo(response.fromAccountBalance())
        );

        assertEquals(
                0,
                BigDecimal.valueOf(1150000)
                        .compareTo(response.toAccountBalance())
        );

        verifyNoInteractions(accountRepository);

        verify(bankTransactionRepository, never())
                .save(any(BankTransaction.class));
    }
}