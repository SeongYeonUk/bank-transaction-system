package com.bankproject.transaction.transfer;

import com.bankproject.transaction.account.Account;
import com.bankproject.transaction.account.AccountRepository;
import com.bankproject.transaction.transaction.BankTransaction;
import com.bankproject.transaction.transaction.BankTransactionRepository;
import com.bankproject.transaction.transaction.TransactionStatus;
import com.bankproject.transaction.transaction.TransactionType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class TransferService {

    private final AccountRepository accountRepository;
    private final BankTransactionRepository bankTransactionRepository;

    @Transactional
    public TransferResponse transfer(
            TransferRequest request,
            String idempotencyKey
    ) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Idempotency-Key는 필수입니다."
            );
        }

        if (idempotencyKey.length() > 64) {
            throw new IllegalArgumentException(
                    "Idempotency-Key는 64자를 초과할 수 없습니다."
            );
        }

        // 이미 처리한 요청인지 먼저 확인
        BankTransaction existingTransaction =
                bankTransactionRepository
                        .findByIdempotencyKey(idempotencyKey)
                        .orElse(null);

        if (existingTransaction != null) {

            return new TransferResponse(
                    existingTransaction.getId(),
                    existingTransaction.getFromAccountNumber(),
                    existingTransaction.getToAccountNumber(),
                    existingTransaction.getAmount(),
                    existingTransaction.getFromBalanceAfter(),
                    existingTransaction.getToBalanceAfter(),
                    existingTransaction.getCreatedAt(),
                    true
            );
        }

        if (request.fromAccountNumber()
                .equals(request.toAccountNumber())) {

            throw new IllegalArgumentException(
                    "출금 계좌와 입금 계좌는 같을 수 없습니다."
            );
        }

        Account fromAccount = accountRepository
                .findByAccountNumber(request.fromAccountNumber())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "출금 계좌가 존재하지 않습니다."
                        )
                );

        Account toAccount = accountRepository
                .findByAccountNumber(request.toAccountNumber())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "입금 계좌가 존재하지 않습니다."
                        )
                );

        fromAccount.withdraw(request.amount());

        toAccount.deposit(request.amount());

        BankTransaction transaction = new BankTransaction(
                TransactionType.TRANSFER,
                request.fromAccountNumber(),
                request.toAccountNumber(),
                request.amount(),
                TransactionStatus.SUCCESS,
                idempotencyKey,
                fromAccount.getBalance(),
                toAccount.getBalance()
        );

        BankTransaction savedTransaction =
                bankTransactionRepository.save(transaction);

        return new TransferResponse(
                savedTransaction.getId(),
                fromAccount.getAccountNumber(),
                toAccount.getAccountNumber(),
                request.amount(),
                fromAccount.getBalance(),
                toAccount.getBalance(),
                savedTransaction.getCreatedAt(),
                false
        );
    }

    @Transactional
    public void transferWithForcedError(TransferRequest request) {

        Account fromAccount = accountRepository
                .findByAccountNumber(request.fromAccountNumber())
                .orElseThrow(() ->
                        new IllegalArgumentException("출금 계좌가 존재하지 않습니다.")
                );

        Account toAccount = accountRepository
                .findByAccountNumber(request.toAccountNumber())
                .orElseThrow(() ->
                        new IllegalArgumentException("입금 계좌가 존재하지 않습니다.")
                );

        fromAccount.withdraw(request.amount());

        toAccount.deposit(request.amount());

        // 변경된 계좌 잔액을 DB에 즉시 반영하도록 SQL 실행
        accountRepository.flush();

        // SQL 실행 후 강제 오류 발생
        throw new RuntimeException(
                "Flush 이후 Rollback 테스트를 위한 강제 오류입니다."
        );
    }
}