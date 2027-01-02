package com.alinanazarova.ledger.transfer;

import java.time.Instant;
import java.util.UUID;

public record TransferResponse(
        UUID id,
        TransferType type,
        UUID fromAccountId,
        UUID toAccountId,
        long amountMinor,
        String reference,
        Instant createdAt) {

    public static TransferResponse from(Transfer transfer) {
        return new TransferResponse(
                transfer.getId(),
                transfer.getType(),
                transfer.getFromAccountId(),
                transfer.getToAccountId(),
                transfer.getAmountMinor(),
                transfer.getReference(),
                transfer.getCreatedAt());
    }
}