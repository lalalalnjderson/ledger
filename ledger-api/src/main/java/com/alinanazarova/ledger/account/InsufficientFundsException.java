package com.alinanazarova.ledger.account;

import java.util.UUID;

public class InsufficientFundsException extends RuntimeException {

    public InsufficientFundsException(UUID accountId) {
        super("Account " + accountId + " does not have enough money");
    }
}