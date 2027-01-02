package com.alinanazarova.ledger.account;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(nullable = false, unique = true, length = 34)
    private String number;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus status;

    @Column(name = "balance_minor", nullable = false)
    private long balanceMinor;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Account() {
    }

    public Account(UUID ownerId, String number, String currency) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.number = number;
        this.currency = currency;
        this.status = AccountStatus.ACTIVE;
        this.balanceMinor = 0;
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public void deposit(long amountMinor) {
        checkAmount(amountMinor);
        checkActive();
        balanceMinor += amountMinor;
    }

    public void withdraw(long amountMinor) {
        checkAmount(amountMinor);
        checkActive();
        if (balanceMinor < amountMinor) {
            throw new InsufficientFundsException(id);
        }
        balanceMinor -= amountMinor;
    }

    private void checkAmount(long amountMinor) {
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
    }

    private void checkActive() {
        if (status != AccountStatus.ACTIVE) {
            throw new AccountFrozenException(id);
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getNumber() {
        return number;
    }

    public String getCurrency() {
        return currency;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public long getBalanceMinor() {
        return balanceMinor;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
