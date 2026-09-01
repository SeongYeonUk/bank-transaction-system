package com.bankproject.transaction.transfer;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    @PostMapping
    public TransferResponse transfer(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody TransferRequest request
    ) {
        return transferService.transfer(
                request,
                idempotencyKey
        );
    }

    @PostMapping("/test-rollback")
    public void testRollback(
            @Valid @RequestBody TransferRequest request
    ) {
        transferService.transferWithForcedError(request);
    }
}