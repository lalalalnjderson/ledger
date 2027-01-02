package com.alinanazarova.ledger.account;

import java.util.UUID;

public class AccountFrozenException extends RuntimeException {

    public AccountFrozenException(UUID accountId) {
        super("Account " + accountId + " is frozen");
    }
}