package com.bankproject.transaction.account;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;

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

        return AccountResponse.from(account);
    }
}