package com.alinanazarova.ledger.transfer;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@Tag(name = "Money movement", description = "Deposits, transfers and account history")
public class TransferController {

    private static final String KEY_DESCRIPTION =
            "Unique key per payment. Sending the same key again returns the original result without moving money twice.";

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping("/api/v1/accounts/{accountId}/deposits")
    @Operation(summary = "Deposit money into an account")
    public ResponseEntity<TransferResponse> deposit(
            @PathVariable UUID accountId,
            @Parameter(description = KEY_DESCRIPTION)
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey,
            @Valid @RequestBody DepositRequest request) {
        TransferResult result = transferService.deposit(accountId, idempotencyKey, request.amountMinor(), request.reference());
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(TransferResponse.from(result.transfer()));
    }

    @PostMapping("/api/v1/transfers")
    @Operation(summary = "Transfer money between accounts")
    public ResponseEntity<TransferResponse> transfer(
            @Parameter(description = KEY_DESCRIPTION)
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey,
            @Valid @RequestBody TransferRequest request) {
        TransferResult result = transferService.transfer(idempotencyKey, request.fromAccountId(),
                request.toAccountId(), request.amountMinor(), request.reference());
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(TransferResponse.from(result.transfer()));
    }

    @GetMapping("/api/v1/accounts/{accountId}/entries")
    @Operation(summary = "Get the history of an account")
    public List<LedgerEntryResponse> getEntries(@PathVariable UUID accountId) {
        return transferService.getEntries(accountId).stream()
                .map(LedgerEntryResponse::from)
                .toList();
    }
}