package com.alinanazarova.ledger.transfer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.alinanazarova.ledger.account.Account;
import com.alinanazarova.ledger.account.AccountRepository;
import com.alinanazarova.ledger.account.AccountService;
import com.alinanazarova.ledger.account.InsufficientFundsException;

@SpringBootTest
class TransferConcurrencyTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransferService transferService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Test
    void parallelTransfersKeepBalancesCorrect() throws Exception {
        Account from = accountService.openAccount(UUID.randomUUID());
        Account to = accountService.openAccount(UUID.randomUUID());
        transferService.deposit(from.getId(), UUID.randomUUID().toString(), 10000, null);

        int failures = runInParallel(100, () ->
                transferService.transfer(UUID.randomUUID().toString(), from.getId(), to.getId(), 100, null));

        assertThat(failures).isZero();
        assertThat(balanceOf(from.getId())).isZero();
        assertThat(balanceOf(to.getId())).isEqualTo(10000);
        assertThat(balanceFromEntries(from.getId())).isEqualTo(balanceOf(from.getId()));
        assertThat(balanceFromEntries(to.getId())).isEqualTo(balanceOf(to.getId()));
    }

    @Test
    void parallelTransfersNeverSpendMoreThanTheBalance() throws Exception {
        Account from = accountService.openAccount(UUID.randomUUID());
        Account to = accountService.openAccount(UUID.randomUUID());
        transferService.deposit(from.getId(), UUID.randomUUID().toString(), 1000, null);

        int failures = runInParallel(20, () ->
                transferService.transfer(UUID.randomUUID().toString(), from.getId(), to.getId(), 100, null));

        assertThat(failures).isEqualTo(10);
        assertThat(balanceOf(from.getId())).isZero();
        assertThat(balanceOf(to.getId())).isEqualTo(1000);
    }

    private int runInParallel(int count, Runnable task) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(20);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> results = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            results.add(executor.submit(() -> {
                start.await();
                task.run();
                return null;
            }));
        }
        start.countDown();

        int failures = 0;
        for (Future<?> result : results) {
            try {
                result.get();
            } catch (ExecutionException e) {
                if (!(e.getCause() instanceof InsufficientFundsException)) {
                    System.out.println("Unexpected error: " + e.getCause());
                }
                failures++;
            }
        }
        executor.shutdown();
        return failures;
    }

    private long balanceOf(UUID accountId) {
        return accountRepository.findById(accountId).orElseThrow().getBalanceMinor();
    }

    private long balanceFromEntries(UUID accountId) {
        long balance = 0;
        for (LedgerEntry entry : ledgerEntryRepository.findByAccountIdOrderByCreatedAtDesc(accountId)) {
            if (entry.getDirection() == EntryDirection.CREDIT) {
                balance += entry.getAmountMinor();
            } else {
                balance -= entry.getAmountMinor();
            }
        }
        return balance;
    }
}