package com.alinanazarova.ledger.transfer;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record DepositRequest(
        @Positive long amountMinor,
        @Size(max = 140) String reference) {
}