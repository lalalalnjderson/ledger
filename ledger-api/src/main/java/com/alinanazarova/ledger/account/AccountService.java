package com.alinanazarova.ledger.account;

import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private static final String CURRENCY = "EUR";

    private final AccountRepository accountRepository;
    private final SecureRandom random = new SecureRandom();

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional
    public Account openAccount(UUID ownerId) {
        Account account = new Account(ownerId, generateNumber(), CURRENCY);
        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public Account getAccount(UUID id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Account> getAccountsOfOwner(UUID ownerId) {
        return accountRepository.findByOwnerId(ownerId);
    }

    private String generateNumber() {
        String number;
        do {
            number = "LDG" + String.format("%012d", random.nextLong(1_000_000_000_000L));
        } while (accountRepository.existsByNumber(number));
        return number;
    }
}