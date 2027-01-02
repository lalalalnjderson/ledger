package com.alinanazarova.ledger.account;

import java.time.Instant;
import java.util.UUID;

public record AccountResponse(
        UUID id,
        UUID ownerId,
        String number,
        String currency,
        AccountStatus status,
        long balanceMinor,
        Instant createdAt) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getOwnerId(),
                account.getNumber(),
                account.getCurrency(),
                account.getStatus(),
                account.getBalanceMinor(),
                account.getCreatedAt());
    }
}