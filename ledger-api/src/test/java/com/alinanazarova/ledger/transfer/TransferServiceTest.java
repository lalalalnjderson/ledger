package com.alinanazarova.ledger.transfer;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.alinanazarova.ledger.account.Account;
import com.alinanazarova.ledger.account.AccountNotFoundException;
import com.alinanazarova.ledger.account.AccountRepository;
import com.alinanazarova.ledger.account.InsufficientFundsException;

class TransferServiceTest {

    private AccountRepository accountRepository;
    private TransferRepository transferRepository;
    private LedgerEntryRepository ledgerEntryRepository;
    private TransferService transferService;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        transferRepository = mock(TransferRepository.class);
        ledgerEntryRepository = mock(LedgerEntryRepository.class);
        transferService = new TransferService(accountRepository, transferRepository, ledgerEntryRepository);
    }

    @Test
    void depositAddsMoneyAndSavesTransferAndEntry() {
        Account account = new Account(UUID.randomUUID(), "LDG000000000001", "EUR");
        when(accountRepository.findByIdForUpdate(account.getId())).thenReturn(Optional.of(account));

        TransferResult result = transferService.deposit(account.getId(), "dep-1", 10000, "Salary");

        assertThat(result.created()).isTrue();
        assertThat(account.getBalanceMinor()).isEqualTo(10000);
        verify(transferRepository).save(any(Transfer.class));
        verify(ledgerEntryRepository).save(any(LedgerEntry.class));
    }

    @Test
    void depositWithUsedKeyReturnsExistingTransferAndMovesNoMoney() {
        UUID accountId = UUID.randomUUID();
        Transfer existing = new Transfer("dep-1", TransferType.DEPOSIT, null, accountId, 10000, "Salary");
        when(transferRepository.findByIdempotencyKey("dep-1")).thenReturn(Optional.of(existing));

        TransferResult result = transferService.deposit(accountId, "dep-1", 10000, "Salary");

        assertThat(result.created()).isFalse();
        assertThat(result.transfer()).isSameAs(existing);
        verify(accountRepository, never()).findByIdForUpdate(any());
        verify(ledgerEntryRepository, never()).save(any());
    }

    @Test
    void depositWithUsedKeyButDifferentAmountIsRejected() {
        UUID accountId = UUID.randomUUID();
        Transfer existing = new Transfer("dep-1", TransferType.DEPOSIT, null, accountId, 10000, "Salary");
        when(transferRepository.findByIdempotencyKey("dep-1")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> transferService.deposit(accountId, "dep-1", 5000, "Salary"))
                .isInstanceOf(IdempotencyKeyConflictException.class);
    }

    @Test
    void depositToUnknownAccountIsRejected() {
        UUID accountId = UUID.randomUUID();
        when(accountRepository.findByIdForUpdate(accountId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferService.deposit(accountId, "dep-1", 10000, null))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void transferMovesMoneyBetweenAccounts() {
        Account from = new Account(UUID.randomUUID(), "LDG000000000001", "EUR");
        Account to = new Account(UUID.randomUUID(), "LDG000000000002", "EUR");
        from.deposit(10000);
        when(accountRepository.findByIdForUpdate(from.getId())).thenReturn(Optional.of(from));
        when(accountRepository.findByIdForUpdate(to.getId())).thenReturn(Optional.of(to));

        TransferResult result = transferService.transfer("tr-1", from.getId(), to.getId(), 2500, "Rent");

        assertThat(result.created()).isTrue();
        assertThat(from.getBalanceMinor()).isEqualTo(7500);
        assertThat(to.getBalanceMinor()).isEqualTo(2500);
        verify(ledgerEntryRepository).saveAll(anyList());
    }

    @Test
    void transferWithoutEnoughMoneyIsRejected() {
        Account from = new Account(UUID.randomUUID(), "LDG000000000001", "EUR");
        Account to = new Account(UUID.randomUUID(), "LDG000000000002", "EUR");
        from.deposit(1000);
        when(accountRepository.findByIdForUpdate(from.getId())).thenReturn(Optional.of(from));
        when(accountRepository.findByIdForUpdate(to.getId())).thenReturn(Optional.of(to));

        assertThatThrownBy(() -> transferService.transfer("tr-1", from.getId(), to.getId(), 2500, null))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(to.getBalanceMinor()).isZero();
        verify(transferRepository, never()).save(any());
    }

    @Test
    void transferToSameAccountIsRejected() {
        UUID accountId = UUID.randomUUID();

        assertThatThrownBy(() -> transferService.transfer("tr-1", accountId, accountId, 2500, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}