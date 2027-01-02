package com.alinanazarova.ledger.transfer;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alinanazarova.ledger.account.Account;
import com.alinanazarova.ledger.account.AccountNotFoundException;
import com.alinanazarova.ledger.account.AccountRepository;

@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    public TransferService(AccountRepository accountRepository,
                           TransferRepository transferRepository,
                           LedgerEntryRepository ledgerEntryRepository) {
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    @Transactional
    public TransferResult deposit(UUID accountId, String idempotencyKey, long amountMinor, String reference) {
        Optional<Transfer> existing = findExisting(idempotencyKey, TransferType.DEPOSIT, null, accountId, amountMinor);
        if (existing.isPresent()) {
            return new TransferResult(existing.get(), false);
        }

        Account account = lockAccount(accountId);
        account.deposit(amountMinor);

        Transfer transfer = new Transfer(idempotencyKey, TransferType.DEPOSIT, null, accountId, amountMinor, reference);
        transferRepository.save(transfer);
        ledgerEntryRepository.save(new LedgerEntry(transfer.getId(), accountId, EntryDirection.CREDIT, amountMinor));

        return new TransferResult(transfer, true);
    }

    @Transactional
    public TransferResult transfer(String idempotencyKey, UUID fromAccountId, UUID toAccountId,
                                   long amountMinor, String reference) {
        if (fromAccountId.equals(toAccountId)) {
            throw new IllegalArgumentException("Cannot transfer to the same account");
        }

        Optional<Transfer> existing = findExisting(idempotencyKey, TransferType.TRANSFER, fromAccountId, toAccountId, amountMinor);
        if (existing.isPresent()) {
            return new TransferResult(existing.get(), false);
        }

        boolean fromFirst = fromAccountId.compareTo(toAccountId) < 0;
        Account first = lockAccount(fromFirst ? fromAccountId : toAccountId);
        Account second = lockAccount(fromFirst ? toAccountId : fromAccountId);
        Account from = fromFirst ? first : second;
        Account to = fromFirst ? second : first;

        from.withdraw(amountMinor);
        to.deposit(amountMinor);

        Transfer transfer = new Transfer(idempotencyKey, TransferType.TRANSFER, fromAccountId, toAccountId, amountMinor, reference);
        transferRepository.save(transfer);
        ledgerEntryRepository.saveAll(List.of(
                new LedgerEntry(transfer.getId(), fromAccountId, EntryDirection.DEBIT, amountMinor),
                new LedgerEntry(transfer.getId(), toAccountId, EntryDirection.CREDIT, amountMinor)));

        return new TransferResult(transfer, true);
    }

    @Transactional(readOnly = true)
    public List<LedgerEntry> getEntries(UUID accountId) {
        loadAccount(accountId);
        return ledgerEntryRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
    }

    private Optional<Transfer> findExisting(String idempotencyKey, TransferType type, UUID fromAccountId,
                                            UUID toAccountId, long amountMinor) {
        Optional<Transfer> existing = transferRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        Transfer transfer = existing.get();
        boolean sameRequest = transfer.getType() == type
                && Objects.equals(transfer.getFromAccountId(), fromAccountId)
                && transfer.getToAccountId().equals(toAccountId)
                && transfer.getAmountMinor() == amountMinor;
        if (!sameRequest) {
            throw new IdempotencyKeyConflictException(idempotencyKey);
        }
        return existing;
    }

    private Account loadAccount(UUID accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }

    private Account lockAccount(UUID accountId) {
        return accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }
}