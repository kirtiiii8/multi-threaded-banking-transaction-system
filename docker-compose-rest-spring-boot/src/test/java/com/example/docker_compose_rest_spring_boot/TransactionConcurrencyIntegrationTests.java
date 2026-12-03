package com.example.docker_compose_rest_spring_boot;
import com.example.docker_compose_rest_spring_boot.dto.WithdrawRequest;
import com.example.docker_compose_rest_spring_boot.exception.InsufficientBalanceException;
import com.example.docker_compose_rest_spring_boot.repository.FailedTransactionRepository;

import static org.junit.jupiter.api.Assertions.assertTrue;
import com.example.docker_compose_rest_spring_boot.dto.DepositRequest;
import com.example.docker_compose_rest_spring_boot.dto.TransferRequest;
import com.example.docker_compose_rest_spring_boot.entity.Account;
import com.example.docker_compose_rest_spring_boot.entity.Customer;
import com.example.docker_compose_rest_spring_boot.entity.BankTransaction;
import com.example.docker_compose_rest_spring_boot.repository.AccountRepository;
import com.example.docker_compose_rest_spring_boot.repository.BankTransactionRepository;
import com.example.docker_compose_rest_spring_boot.repository.CustomerRepository;
import com.example.docker_compose_rest_spring_boot.service.TransactionService;

import org.junit.jupiter.api.Test;
import com.example.docker_compose_rest_spring_boot.exception.DuplicateTransactionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class TransactionConcurrencyIntegrationTests {

    @Autowired
    private TransactionService transactionService;
    @Autowired
    private FailedTransactionRepository failedTransactionRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BankTransactionRepository transactionRepository;

    @Test
    void shouldHandleConcurrentDepositsWithoutLosingUpdates() throws Exception {

        Customer customer = null;
        Account account = null;
        ExecutorService executor = Executors.newFixedThreadPool(10);

        try {
            customer = new Customer();
            customer.setName("Concurrency Test");
            customer.setEmail("concurrency_" + System.nanoTime() + "@test.com");
            customer.setPhone(String.valueOf(System.nanoTime()).substring(0, 10));
            customer = customerRepository.saveAndFlush(customer);

            account = new Account();
            account.setAccountNumber("CONC" + System.nanoTime());
            account.setBalance(new BigDecimal("100.00"));
            account.setStatus("ACTIVE");
            account.setCustomer(customer);
            account = accountRepository.saveAndFlush(account);

            final String accountNumber = account.getAccountNumber();

            int threadCount = 10;
            int depositsPerThread = 10;

            CountDownLatch ready = new CountDownLatch(threadCount);
            CountDownLatch start = new CountDownLatch(1);

            List<Future<?>> futures = new java.util.ArrayList<>();

            for (int i = 0; i < threadCount; i++) {
                final int threadNumber = i;

                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();

                    for (int j = 0; j < depositsPerThread; j++) {
                        DepositRequest request = new DepositRequest();
                        request.setAccountNumber(accountNumber);
                        request.setAmount(new BigDecimal("1.00"));
                        request.setIdempotencyKey(
                            "CONC-" + threadNumber + "-" + j + "-" + System.nanoTime()
                        );

                        transactionService.deposit(request);
                    }
                    return null;
                }));
            }

            if (!ready.await(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Threads did not become ready in time");
            }

            start.countDown();

            for (Future<?> future : futures) {
                future.get(90, TimeUnit.SECONDS);
            }

            Account updatedAccount = accountRepository
                .findById(account.getAccountId())
                .orElseThrow();

            BigDecimal expectedBalance = new BigDecimal("200.00");

            assertEquals(
                0,
                expectedBalance.compareTo(updatedAccount.getBalance()),
                "Balance mismatch: concurrent deposits may have lost updates"
            );

            System.out.println("CONCURRENCY TEST PASSED");
            System.out.println("Threads: " + threadCount);
            System.out.println("Total deposits: " + (threadCount * depositsPerThread));
            System.out.println("Final balance: " + updatedAccount.getBalance());
        } finally {
            executor.shutdownNow();

            if (account != null) {
                List<BankTransaction> transactions =
                    transactionRepository
                        .findBySourceAccountAccountIdOrDestinationAccountAccountId(
                            account.getAccountId(),
                            account.getAccountId()
                        );

                transactionRepository.deleteAll(transactions);
                accountRepository.delete(account);
            }

            if (customer != null) {
                customerRepository.delete(customer);
            }
        }
    }
    @Test
void shouldPreventNegativeBalanceDuringConcurrentWithdrawals() throws Exception {

    Customer customer = null;
    Account account = null;

    ExecutorService executor = Executors.newFixedThreadPool(2);

    long failedBefore = failedTransactionRepository.count();

    try {
        customer = new Customer();
        customer.setName("Withdrawal Race Test");
        customer.setEmail("withdraw_" + System.nanoTime() + "@test.com");
        customer.setPhone(String.valueOf(System.nanoTime()).substring(0, 10));
        customer = customerRepository.saveAndFlush(customer);

        account = new Account();
        account.setAccountNumber("WITH" + System.nanoTime());
        account.setBalance(new BigDecimal("10000.00"));
        account.setStatus("ACTIVE");
        account.setCustomer(customer);
        account = accountRepository.saveAndFlush(account);

        final String accountNumber = account.getAccountNumber();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        List<Future<Boolean>> futures = new java.util.ArrayList<>();

        String[] keys = {
            "WITHDRAW-5000-" + System.nanoTime(),
            "WITHDRAW-7000-" + System.nanoTime()
        };

        String[] amounts = {"5000.00", "7000.00"};

        for (int i = 0; i < 2; i++) {
            final int index = i;

            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();

                WithdrawRequest request = new WithdrawRequest();
                request.setAccountNumber(accountNumber);
                request.setAmount(new BigDecimal(amounts[index]));
                request.setIdempotencyKey(keys[index]);

                try {
                    transactionService.withdraw(request);
                    return true;
                } catch (InsufficientBalanceException exception) {
                    return false;
                }
            }));
        }

        assertTrue(ready.await(30, TimeUnit.SECONDS));

        start.countDown();

        int successful = 0;
        int rejected = 0;

        for (Future<Boolean> future : futures) {
            if (future.get(60, TimeUnit.SECONDS)) {
                successful++;
            } else {
                rejected++;
            }
        }

        Account updated = accountRepository
            .findById(account.getAccountId())
            .orElseThrow();

        BigDecimal balance = updated.getBalance();

        assertEquals(1, successful);
        assertEquals(1, rejected);

        assertTrue(
            balance.compareTo(BigDecimal.ZERO) >= 0,
            "Account balance must never become negative"
        );

        assertTrue(
            balance.compareTo(new BigDecimal("5000.00")) == 0 ||
            balance.compareTo(new BigDecimal("3000.00")) == 0,
            "Unexpected final account balance: " + balance
        );

        assertEquals(
            failedBefore + 1,
            failedTransactionRepository.count(),
            "Failed withdrawal must be recorded in failed_transaction"
        );

        System.out.println("WITHDRAWAL CONCURRENCY TEST PASSED");
        System.out.println("Successful withdrawals: " + successful);
        System.out.println("Rejected withdrawals: " + rejected);
        System.out.println("Final balance: " + balance);

    } finally {
        executor.shutdownNow();

        if (account != null) {
            List<BankTransaction> transactions =
                transactionRepository
                    .findBySourceAccountAccountIdOrDestinationAccountAccountId(
                        account.getAccountId(),
                        account.getAccountId()
                    );

            transactionRepository.deleteAll(transactions);
            accountRepository.delete(account);
        }

        if (customer != null) {
            customerRepository.delete(customer);
        }
    }
}

    @Test
    void shouldPreventDuplicateDepositUsingSameIdempotencyKey() {

        Customer customer = null;
        Account account = null;

        long failedBefore = failedTransactionRepository.count();

        String key = "IDEMPOTENCY-" + System.nanoTime();

        try {
            customer = new Customer();
            customer.setName("Idempotency Test");
            customer.setEmail("idem_" + System.nanoTime() + "@test.com");
            customer.setPhone(String.valueOf(System.nanoTime()).substring(0, 10));
            customer = customerRepository.saveAndFlush(customer);

            account = new Account();
            account.setAccountNumber("IDEM" + System.nanoTime());
            account.setBalance(new BigDecimal("100.00"));
            account.setStatus("ACTIVE");
            account.setCustomer(customer);
            account = accountRepository.saveAndFlush(account);

            DepositRequest request = new DepositRequest();
            request.setAccountNumber(account.getAccountNumber());
            request.setAmount(new BigDecimal("100.00"));
            request.setIdempotencyKey(key);

            BankTransaction first = transactionService.deposit(request);

            BankTransaction replay = transactionService.deposit(request);

            Account updated = accountRepository.findById(account.getAccountId())
                .orElseThrow();

            assertEquals(
                0,
                new BigDecimal("200.00").compareTo(updated.getBalance()),
                "Duplicate request must not deposit money twice"
            );

            assertEquals(
                first.getTransactionId(),
                transactionRepository.findByIdempotencyKey(key)
                    .orElseThrow()
                    .getTransactionId()
            );

            assertEquals(
                failedBefore,
                failedTransactionRepository.count(),
                "Identical retry must not be recorded as a failure"
            );

            System.out.println("IDEMPOTENCY TEST PASSED");
            System.out.println("Initial balance: 100.00");
            System.out.println("Final balance: " + updated.getBalance());
            assertEquals(first.getTransactionId(), replay.getTransactionId(), "Replay must return original transaction");
            System.out.println("Identical retry returned original transaction");

        } finally {
            if (account != null) {
                List<BankTransaction> transactions =
                    transactionRepository
                        .findBySourceAccountAccountIdOrDestinationAccountAccountId(
                            account.getAccountId(),
                            account.getAccountId()
                        );

                transactionRepository.deleteAll(transactions);
                accountRepository.delete(account);
            }

            if (customer != null) {
                customerRepository.delete(customer);
            }
        }
    }


    @Test
    void shouldRejectSameIdempotencyKeyWithDifferentRequest() {

        Customer customer = null;
        Account account = null;

        String key = "IDEM-DIFFERENT-" + System.nanoTime();

        try {
            customer = new Customer();
            customer.setName("Idempotency Different Test");
            customer.setEmail("idem_diff_" + System.nanoTime() + "@test.com");
            customer.setPhone(String.valueOf(System.nanoTime()).substring(0, 10));
            customer = customerRepository.saveAndFlush(customer);

            account = new Account();
            account.setAccountNumber("IDEMD" + System.nanoTime());
            account.setBalance(new BigDecimal("100.00"));
            account.setStatus("ACTIVE");
            account.setCustomer(customer);
            account = accountRepository.saveAndFlush(account);

            DepositRequest first = new DepositRequest();
            first.setAccountNumber(account.getAccountNumber());
            first.setAmount(new BigDecimal("100.00"));
            first.setIdempotencyKey(key);

            transactionService.deposit(first);

            DepositRequest second = new DepositRequest();
            second.setAccountNumber(account.getAccountNumber());
            second.setAmount(new BigDecimal("200.00"));
            second.setIdempotencyKey(key);

            org.junit.jupiter.api.Assertions.assertThrows(
                DuplicateTransactionException.class,
                () -> transactionService.deposit(second)
            );

            Account updated = accountRepository.findById(account.getAccountId())
                .orElseThrow();

            assertEquals(
                0,
                new BigDecimal("200.00").compareTo(updated.getBalance()),
                "Different request with same key must not change balance"
            );

            System.out.println("SAME KEY DIFFERENT REQUEST TEST PASSED");

        } finally {
            if (account != null) {
                List<BankTransaction> transactions =
                    transactionRepository
                        .findBySourceAccountAccountIdOrDestinationAccountAccountId(
                            account.getAccountId(),
                            account.getAccountId()
                        );

                transactionRepository.deleteAll(transactions);
                accountRepository.delete(account);
            }

            if (customer != null) {
                customerRepository.delete(customer);
            }
        }
    }

    @Test
    void shouldReturnSameTransactionForTenSimultaneousIdenticalDeposits() throws Exception {
        Customer customer = null;
        Account account = null;
        ExecutorService executor = Executors.newFixedThreadPool(10);

        String key = "IDEM-CONCURRENT-" + System.nanoTime();

        try {
            customer = new Customer();
            customer.setName("Concurrent Idempotency Test");
            customer.setEmail("idem_concurrent_" + System.nanoTime() + "@test.com");
            customer.setPhone(String.valueOf(System.nanoTime()).substring(0, 10));
            customer = customerRepository.saveAndFlush(customer);

            account = new Account();
            account.setAccountNumber("IDEMC" + System.nanoTime());
            account.setBalance(new BigDecimal("100.00"));
            account.setStatus("ACTIVE");
            account.setCustomer(customer);
            account = accountRepository.saveAndFlush(account);

            final String accountNumber = account.getAccountNumber();

            CountDownLatch ready = new CountDownLatch(10);
            CountDownLatch start = new CountDownLatch(1);
            List<Future<BankTransaction>> futures = new java.util.ArrayList<>();

            for (int i = 0; i < 10; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Start signal timeout");
                    }

                    DepositRequest request = new DepositRequest();
                    request.setAccountNumber(accountNumber);
                    request.setAmount(new BigDecimal("50.00"));
                    request.setIdempotencyKey(key);

                    return transactionService.deposit(request);
                }));
            }

            assertTrue(ready.await(10, TimeUnit.SECONDS),
                    "All ten threads should be ready");

            start.countDown();

            List<String> transactionIds = new java.util.ArrayList<>();
            for (Future<BankTransaction> future : futures) {
                transactionIds.add(future.get(30, TimeUnit.SECONDS).getTransactionId());
            }

            assertEquals(1, transactionIds.stream().distinct().count(),
                    "All ten requests must return the same transaction ID");

            Account updated = accountRepository.findById(account.getAccountId())
                    .orElseThrow();

            assertEquals(0, new BigDecimal("150.00").compareTo(updated.getBalance()),
                    "Only one deposit of 50.00 should be applied");

            assertEquals(1,
                    transactionRepository.findByIdempotencyKey(key).stream().count(),
                    "Only one transaction should exist for the shared key");

            System.out.println("10 SIMULTANEOUS IDEMPOTENCY TEST PASSED");
            System.out.println("Same transaction ID returned to all 10 requests");
            System.out.println("Final balance: " + updated.getBalance());

        } finally {
            executor.shutdownNow();

            if (account != null) {
                List<BankTransaction> transactions =
                        transactionRepository
                                .findBySourceAccountAccountIdOrDestinationAccountAccountId(
                                        account.getAccountId(), account.getAccountId());

                transactionRepository.deleteAll(transactions);
                accountRepository.delete(account);
            }

            if (customer != null) {
                customerRepository.delete(customer);
            }
        }
    }

    @Test
    void shouldReturnOriginalTransactionForIdenticalWithdrawalRetry() {
        Customer customer = null;
        Account account = null;
        String key = "WITHDRAW-IDEM-SAME-" + System.nanoTime();

        try {
            customer = new Customer();
            customer.setName("Withdrawal Idempotency Same Test");
            customer.setEmail("withdraw_same_" + System.nanoTime() + "@test.com");
            customer.setPhone(String.valueOf(System.nanoTime()).substring(0, 10));
            customer = customerRepository.saveAndFlush(customer);

            account = new Account();
            account.setAccountNumber("WDS" + System.nanoTime());
            account.setBalance(new BigDecimal("100.00"));
            account.setStatus("ACTIVE");
            account.setCustomer(customer);
            account = accountRepository.saveAndFlush(account);

            WithdrawRequest request = new WithdrawRequest();
            request.setAccountNumber(account.getAccountNumber());
            request.setAmount(new BigDecimal("25.00"));
            request.setIdempotencyKey(key);

            BankTransaction first = transactionService.withdraw(request);
            BankTransaction replay = transactionService.withdraw(request);

            Account updated = accountRepository.findById(account.getAccountId())
                    .orElseThrow();

            assertEquals(first.getTransactionId(), replay.getTransactionId(),
                    "Identical retry must return the original transaction");

            assertEquals(0, new BigDecimal("75.00").compareTo(updated.getBalance()),
                    "Identical retry must not withdraw money twice");

            System.out.println("WITHDRAWAL SAME-REQUEST IDEMPOTENCY TEST PASSED");

        } finally {
            if (account != null) {
                List<BankTransaction> transactions =
                        transactionRepository
                                .findBySourceAccountAccountIdOrDestinationAccountAccountId(
                                        account.getAccountId(), account.getAccountId());

                transactionRepository.deleteAll(transactions);
                accountRepository.delete(account);
            }

            if (customer != null) {
                customerRepository.delete(customer);
            }
        }
    }

    @Test
    void shouldRejectDifferentWithdrawalRequestWithSameIdempotencyKey() {
        Customer customer = null;
        Account account = null;
        String key = "WITHDRAW-IDEM-DIFF-" + System.nanoTime();

        try {
            customer = new Customer();
            customer.setName("Withdrawal Idempotency Different Test");
            customer.setEmail("withdraw_diff_" + System.nanoTime() + "@test.com");
            customer.setPhone(String.valueOf(System.nanoTime()).substring(0, 10));
            customer = customerRepository.saveAndFlush(customer);

            account = new Account();
            account.setAccountNumber("WDD" + System.nanoTime());
            account.setBalance(new BigDecimal("100.00"));
            account.setStatus("ACTIVE");
            account.setCustomer(customer);
            account = accountRepository.saveAndFlush(account);

            WithdrawRequest first = new WithdrawRequest();
            first.setAccountNumber(account.getAccountNumber());
            first.setAmount(new BigDecimal("25.00"));
            first.setIdempotencyKey(key);

            transactionService.withdraw(first);

            WithdrawRequest second = new WithdrawRequest();
            second.setAccountNumber(account.getAccountNumber());
            second.setAmount(new BigDecimal("30.00"));
            second.setIdempotencyKey(key);

            org.junit.jupiter.api.Assertions.assertThrows(
                    DuplicateTransactionException.class,
                    () -> transactionService.withdraw(second)
            );

            Account updated = accountRepository.findById(account.getAccountId())
                    .orElseThrow();

            assertEquals(0, new BigDecimal("75.00").compareTo(updated.getBalance()),
                    "Different request with same key must not withdraw again");

            System.out.println("WITHDRAWAL DIFFERENT-REQUEST IDEMPOTENCY TEST PASSED");

        } finally {
            if (account != null) {
                List<BankTransaction> transactions =
                        transactionRepository
                                .findBySourceAccountAccountIdOrDestinationAccountAccountId(
                                        account.getAccountId(), account.getAccountId());

                transactionRepository.deleteAll(transactions);
                accountRepository.delete(account);
            }

            if (customer != null) {
                customerRepository.delete(customer);
            }
        }
    }

    @Test
    void shouldReturnOriginalTransactionForIdenticalTransferRetry() {
        Customer customer = null;
        Account source = null;
        Account destination = null;
        String key = "TRANSFER-IDEM-SAME-" + System.nanoTime();

        try {
            customer = new Customer();
            customer.setName("Transfer Idempotency Same Test");
            customer.setEmail("transfer_same_" + System.nanoTime() + "@test.com");
            customer.setPhone(String.valueOf(System.nanoTime()).substring(0, 10));
            customer = customerRepository.saveAndFlush(customer);

            source = new Account();
            source.setAccountNumber("TRS" + System.nanoTime());
            source.setBalance(new BigDecimal("100.00"));
            source.setStatus("ACTIVE");
            source.setCustomer(customer);
            source = accountRepository.saveAndFlush(source);

            destination = new Account();
            destination.setAccountNumber("TRD" + System.nanoTime());
            destination.setBalance(new BigDecimal("50.00"));
            destination.setStatus("ACTIVE");
            destination.setCustomer(customer);
            destination = accountRepository.saveAndFlush(destination);

            TransferRequest request = new TransferRequest();
            request.setSourceAccountNumber(source.getAccountNumber());
            request.setDestinationAccountNumber(destination.getAccountNumber());
            request.setAmount(new BigDecimal("25.00"));
            request.setIdempotencyKey(key);

            BankTransaction first = transactionService.transfer(request);
            BankTransaction replay = transactionService.transfer(request);

            assertEquals(first.getTransactionId(), replay.getTransactionId(),
                    "Identical retry must return the original transaction");

            Account updatedSource = accountRepository.findById(source.getAccountId()).orElseThrow();
            Account updatedDestination = accountRepository.findById(destination.getAccountId()).orElseThrow();

            assertEquals(0, new BigDecimal("75.00").compareTo(updatedSource.getBalance()));
            assertEquals(0, new BigDecimal("75.00").compareTo(updatedDestination.getBalance()));

            System.out.println("TRANSFER SAME-REQUEST IDEMPOTENCY TEST PASSED");
        } finally {
            if (source != null) {
                List<BankTransaction> transactions =
                        transactionRepository.findBySourceAccountAccountIdOrDestinationAccountAccountId(
                                source.getAccountId(), source.getAccountId());
                transactionRepository.deleteAll(transactions);
            }
            if (destination != null) accountRepository.delete(destination);
            if (source != null) accountRepository.delete(source);
            if (customer != null) customerRepository.delete(customer);
        }
    }

    @Test
    void shouldRejectDifferentTransferRequestWithSameIdempotencyKey() {
        Customer customer = null;
        Account source = null;
        Account destination = null;
        String key = "TRANSFER-IDEM-DIFF-" + System.nanoTime();

        try {
            customer = new Customer();
            customer.setName("Transfer Idempotency Different Test");
            customer.setEmail("transfer_diff_" + System.nanoTime() + "@test.com");
            customer.setPhone(String.valueOf(System.nanoTime()).substring(0, 10));
            customer = customerRepository.saveAndFlush(customer);

            source = new Account();
            source.setAccountNumber("TRS" + System.nanoTime());
            source.setBalance(new BigDecimal("100.00"));
            source.setStatus("ACTIVE");
            source.setCustomer(customer);
            source = accountRepository.saveAndFlush(source);

            destination = new Account();
            destination.setAccountNumber("TRD" + System.nanoTime());
            destination.setBalance(new BigDecimal("50.00"));
            destination.setStatus("ACTIVE");
            destination.setCustomer(customer);
            destination = accountRepository.saveAndFlush(destination);

            TransferRequest first = new TransferRequest();
            first.setSourceAccountNumber(source.getAccountNumber());
            first.setDestinationAccountNumber(destination.getAccountNumber());
            first.setAmount(new BigDecimal("25.00"));
            first.setIdempotencyKey(key);

            transactionService.transfer(first);

            TransferRequest second = new TransferRequest();
            second.setSourceAccountNumber(source.getAccountNumber());
            second.setDestinationAccountNumber(destination.getAccountNumber());
            second.setAmount(new BigDecimal("30.00"));
            second.setIdempotencyKey(key);

            org.junit.jupiter.api.Assertions.assertThrows(
                    DuplicateTransactionException.class,
                    () -> transactionService.transfer(second)
            );

            Account updatedSource = accountRepository.findById(source.getAccountId()).orElseThrow();
            Account updatedDestination = accountRepository.findById(destination.getAccountId()).orElseThrow();

            assertEquals(0, new BigDecimal("75.00").compareTo(updatedSource.getBalance()));
            assertEquals(0, new BigDecimal("75.00").compareTo(updatedDestination.getBalance()));

            System.out.println("TRANSFER DIFFERENT-REQUEST IDEMPOTENCY TEST PASSED");
        } finally {
            if (source != null) {
                List<BankTransaction> transactions =
                        transactionRepository.findBySourceAccountAccountIdOrDestinationAccountAccountId(
                                source.getAccountId(), source.getAccountId());
                transactionRepository.deleteAll(transactions);
            }
            if (destination != null) accountRepository.delete(destination);
            if (source != null) accountRepository.delete(source);
            if (customer != null) customerRepository.delete(customer);
        }
    }

    @Test
    void shouldCompleteOppositeDirectionTransfersWithoutDeadlock() throws Exception {
        Customer customer = null;
        Account accountA = null;
        Account accountB = null;
        String keyA = "TRANSFER-CONC-A-" + System.nanoTime();
        String keyB = "TRANSFER-CONC-B-" + System.nanoTime();
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            customer = new Customer();
            customer.setName("Opposite Transfer Concurrency Test");
            customer.setEmail("transfer_conc_" + System.nanoTime() + "@test.com");
            customer.setPhone(String.valueOf(System.nanoTime()).substring(0, 10));
            customer = customerRepository.saveAndFlush(customer);

            accountA = new Account();
            accountA.setAccountNumber("TRA" + System.nanoTime());
            accountA.setBalance(new BigDecimal("100.00"));
            accountA.setStatus("ACTIVE");
            accountA.setCustomer(customer);
            accountA = accountRepository.saveAndFlush(accountA);

            accountB = new Account();
            accountB.setAccountNumber("TRB" + System.nanoTime());
            accountB.setBalance(new BigDecimal("100.00"));
            accountB.setStatus("ACTIVE");
            accountB.setCustomer(customer);
            accountB = accountRepository.saveAndFlush(accountB);

            final String numberA = accountA.getAccountNumber();
            final String numberB = accountB.getAccountNumber();

            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);

            Future<BankTransaction> transferAtoB = executor.submit(() -> {
                ready.countDown();
                start.await();

                TransferRequest request = new TransferRequest();
                request.setSourceAccountNumber(numberA);
                request.setDestinationAccountNumber(numberB);
                request.setAmount(new BigDecimal("10.00"));
                request.setIdempotencyKey(keyA);
                return transactionService.transfer(request);
            });

            Future<BankTransaction> transferBtoA = executor.submit(() -> {
                ready.countDown();
                start.await();

                TransferRequest request = new TransferRequest();
                request.setSourceAccountNumber(numberB);
                request.setDestinationAccountNumber(numberA);
                request.setAmount(new BigDecimal("10.00"));
                request.setIdempotencyKey(keyB);
                return transactionService.transfer(request);
            });

            assertTrue(ready.await(10, TimeUnit.SECONDS),
                    "Both transfer threads should be ready");

            start.countDown();

            BankTransaction resultA = transferAtoB.get(30, TimeUnit.SECONDS);
            BankTransaction resultB = transferBtoA.get(30, TimeUnit.SECONDS);

            assertTrue(resultA != null && resultB != null,
                    "Both opposite-direction transfers should complete");

            Account updatedA = accountRepository.findById(accountA.getAccountId()).orElseThrow();
            Account updatedB = accountRepository.findById(accountB.getAccountId()).orElseThrow();

            assertEquals(0, new BigDecimal("100.00").compareTo(updatedA.getBalance()),
                    "Account A balance should be conserved");
            assertEquals(0, new BigDecimal("100.00").compareTo(updatedB.getBalance()),
                    "Account B balance should be conserved");

            System.out.println("OPPOSITE-DIRECTION TRANSFER CONCURRENCY TEST PASSED");
        } finally {
            executor.shutdownNow();

            transactionRepository.findByIdempotencyKey(keyA)
                    .ifPresent(transactionRepository::delete);
            transactionRepository.findByIdempotencyKey(keyB)
                    .ifPresent(transactionRepository::delete);

            if (accountB != null) accountRepository.delete(accountB);
            if (accountA != null) accountRepository.delete(accountA);
            if (customer != null) customerRepository.delete(customer);
        }
    }
}