package com.bankproject.transaction.account;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.bankproject.transaction.transaction.TransactionResponse;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(
            @Valid @RequestBody AccountCreateRequest request
    ) {
        return accountService.createAccount(request);
    }

    @GetMapping("/{accountNumber}")
    public AccountResponse getAccount(
            @PathVariable String accountNumber
    ) {
        return accountService.getAccount(accountNumber);
    }

    @PostMapping("/{accountNumber}/deposit")
    public AccountResponse deposit(
            @PathVariable String accountNumber,
            @Valid @RequestBody AmountRequest request
    ) {
        return accountService.deposit(accountNumber, request);
    }

    @PostMapping("/{accountNumber}/withdraw")
    public AccountResponse withdraw(
            @PathVariable String accountNumber,
            @Valid @RequestBody AmountRequest request
    ) {
        return accountService.withdraw(accountNumber, request);
    }

    @GetMapping("/{accountNumber}/transactions")
    public List<TransactionResponse> getTransactions(
            @PathVariable String accountNumber
    ) {
        return accountService.getTransactions(accountNumber);
    }

    @PostMapping("/{accountNumber}/withdraw-concurrent-test")
    public AccountResponse withdrawConcurrentTest(
            @PathVariable String accountNumber,
            @Valid @RequestBody AmountRequest request
    ) {
        return accountService.withdrawWithDelay(
                accountNumber,
                request
        );
    }

    @PostMapping("/{accountNumber}/withdraw-concurrent-lock-test")
    public AccountResponse withdrawConcurrentLockTest(
            @PathVariable String accountNumber,
            @Valid @RequestBody AmountRequest request
    ) {
        return accountService.withdrawWithDelayAndLock(
                accountNumber,
                request
        );
    }
}