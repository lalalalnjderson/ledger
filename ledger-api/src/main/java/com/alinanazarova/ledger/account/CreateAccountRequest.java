package com.alinanazarova.ledger.account;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record CreateAccountRequest(@NotNull UUID ownerId) {
}