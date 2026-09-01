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
    public TransferResponse transfer(TransferRequest request) {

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
                TransactionStatus.SUCCESS
        );

        bankTransactionRepository.save(transaction);

        return new TransferResponse(
                fromAccount.getAccountNumber(),
                toAccount.getAccountNumber(),
                request.amount(),
                fromAccount.getBalance(),
                toAccount.getBalance(),
                LocalDateTime.now()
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

        throw new RuntimeException(
                "Rollback 테스트를 위한 강제 오류입니다."
        );
    }
}