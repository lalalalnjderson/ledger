package com.alinanazarova.ledger.transfer;

import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(
        UUID id,
        UUID transferId,
        EntryDirection direction,
        long amountMinor,
        Instant createdAt) {

    public static LedgerEntryResponse from(LedgerEntry entry) {
        return new LedgerEntryResponse(
                entry.getId(),
                entry.getTransferId(),
                entry.getDirection(),
                entry.getAmountMinor(),
                entry.getCreatedAt());
    }
}