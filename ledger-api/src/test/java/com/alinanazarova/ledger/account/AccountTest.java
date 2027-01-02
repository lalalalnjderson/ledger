package com.alinanazarova.ledger.account;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;

class AccountTest {

    private Account newAccount() {
        return new Account(UUID.randomUUID(), "LDG000000000001", "EUR");
    }

    @Test
    void depositIncreasesBalance() {
        Account account = newAccount();

        account.deposit(2500);

        assertThat(account.getBalanceMinor()).isEqualTo(2500);
    }

    @Test
    void withdrawDecreasesBalance() {
        Account account = newAccount();
        account.deposit(2500);

        account.withdraw(1000);

        assertThat(account.getBalanceMinor()).isEqualTo(1500);
    }

    @Test
    void withdrawMoreThanBalanceIsRejected() {
        Account account = newAccount();
        account.deposit(1000);

        assertThatThrownBy(() -> account.withdraw(1001))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(account.getBalanceMinor()).isEqualTo(1000);
    }

    @Test
    void zeroOrNegativeAmountIsRejected() {
        Account account = newAccount();

        assertThatThrownBy(() -> account.deposit(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> account.deposit(-5)).isInstanceOf(IllegalArgumentException.class);
    }
}
