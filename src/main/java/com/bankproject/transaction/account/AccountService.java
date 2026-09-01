package com.bankproject.transaction.account;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.bankproject.transaction.transaction.BankTransaction;
import com.bankproject.transaction.transaction.BankTransactionRepository;
import com.bankproject.transaction.transaction.TransactionStatus;
import com.bankproject.transaction.transaction.TransactionType;
import com.bankproject.transaction.transaction.TransactionResponse;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final BankTransactionRepository bankTransactionRepository;

    @Transactional
    public AccountResponse createAccount(AccountCreateRequest request) {

        if (accountRepository.existsByAccountNumber(request.accountNumber())) {
            throw new IllegalArgumentException("이미 존재하는 계좌번호입니다.");
        }

        Account account = new Account(
                request.accountNumber(),
                request.ownerName()
        );

        Account savedAccount = accountRepository.save(account);

        return AccountResponse.from(savedAccount);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(String accountNumber) {

        Account account = accountRepository
                .findByAccountNumber(accountNumber)
                .orElseThrow(() ->
                        new IllegalArgumentException("존재하지 않는 계좌입니다.")
                );

        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse deposit(
            String accountNumber,
            AmountRequest request
    ) {

        Account account = accountRepository
                .findByAccountNumber(accountNumber)
                .orElseThrow(() ->
                        new IllegalArgumentException("존재하지 않는 계좌입니다.")
                );

        account.deposit(request.amount());

        BankTransaction transaction = new BankTransaction(
                TransactionType.DEPOSIT,
                null,
                accountNumber,
                request.amount(),
                TransactionStatus.SUCCESS
        );

        bankTransactionRepository.save(transaction);

        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse withdraw(
            String accountNumber,
            AmountRequest request
    ) {

        Account account = accountRepository
                .findByAccountNumber(accountNumber)
                .orElseThrow(() ->
                        new IllegalArgumentException("존재하지 않는 계좌입니다.")
                );

        account.withdraw(request.amount());

        BankTransaction transaction = new BankTransaction(
                TransactionType.WITHDRAWAL,
                accountNumber,
                null,
                request.amount(),
                TransactionStatus.SUCCESS
        );

        bankTransactionRepository.save(transaction);

        return AccountResponse.from(account);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactions(String accountNumber) {

        if (!accountRepository.existsByAccountNumber(accountNumber)) {
            throw new IllegalArgumentException("존재하지 않는 계좌입니다.");
        }

        return bankTransactionRepository
                .findByFromAccountNumberOrToAccountNumberOrderByCreatedAtDesc(
                        accountNumber,
                        accountNumber
                )
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional
    public AccountResponse withdrawWithDelay(
            String accountNumber,
            AmountRequest request
    ) {

        Account account = accountRepository
                .findByAccountNumber(accountNumber)
                .orElseThrow(() ->
                        new IllegalArgumentException("존재하지 않는 계좌입니다.")
                );

        // 동시성 문제를 재현하기 위한 테스트용 지연
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("동시성 테스트 중 오류가 발생했습니다.");
        }

        account.withdraw(request.amount());

        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse withdrawWithDelayAndLock(
            String accountNumber,
            AmountRequest request
    ) {

        Account account = accountRepository
                .findByAccountNumberWithLock(accountNumber)
                .orElseThrow(() ->
                        new IllegalArgumentException("존재하지 않는 계좌입니다.")
                );

        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(
                    "동시성 테스트 중 오류가 발생했습니다."
            );
        }

        account.withdraw(request.amount());

        return AccountResponse.from(account);
    }
}