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

        Account[] accounts = lockAccounts(
                request.fromAccountNumber(),
                request.toAccountNumber()
        );

        Account fromAccount = accounts[0];
        Account toAccount = accounts[1];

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

    private Account[] lockAccounts(
            String fromAccountNumber,
            String toAccountNumber
    ) {

        String firstNumber;
        String secondNumber;

        if (fromAccountNumber.compareTo(toAccountNumber) < 0) {
            firstNumber = fromAccountNumber;
            secondNumber = toAccountNumber;
        } else {
            firstNumber = toAccountNumber;
            secondNumber = fromAccountNumber;
        }

        Account firstAccount = accountRepository
                .findByAccountNumberWithLock(firstNumber)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "계좌가 존재하지 않습니다."
                        )
                );

        Account secondAccount = accountRepository
                .findByAccountNumberWithLock(secondNumber)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "계좌가 존재하지 않습니다."
                        )
                );

        Account fromAccount =
                firstAccount.getAccountNumber()
                        .equals(fromAccountNumber)
                        ? firstAccount
                        : secondAccount;

        Account toAccount =
                firstAccount.getAccountNumber()
                        .equals(toAccountNumber)
                        ? firstAccount
                        : secondAccount;

        return new Account[]{
                fromAccount,
                toAccount
        };
    }
}