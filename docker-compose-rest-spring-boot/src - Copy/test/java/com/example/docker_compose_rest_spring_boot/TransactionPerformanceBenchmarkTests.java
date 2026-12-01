package com.example.docker_compose_rest_spring_boot;

import com.example.docker_compose_rest_spring_boot.dto.DepositRequest;
import com.example.docker_compose_rest_spring_boot.dto.WithdrawRequest;
import com.example.docker_compose_rest_spring_boot.dto.TransferRequest;
import com.example.docker_compose_rest_spring_boot.entity.Account;
import com.example.docker_compose_rest_spring_boot.entity.Customer;
import com.example.docker_compose_rest_spring_boot.repository.AccountRepository;
import com.example.docker_compose_rest_spring_boot.repository.CustomerRepository;
import com.example.docker_compose_rest_spring_boot.service.TransactionService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class TransactionPerformanceBenchmarkTests {

    private static final int TOTAL_TRANSACTIONS = 50_000;
    private static final int[] THREAD_COUNTS = {1, 5, 10, 20};

    private static final int TRANSACTIONS_PER_RUN = TOTAL_TRANSACTIONS;

    private static final int DEPOSIT_COUNT = 20_000;
    private static final int WITHDRAWAL_COUNT = 20_000;
    private static final int TRANSFER_COUNT = 10_000;

    private static final int ACCOUNT_COUNT = 20;

    private static final BigDecimal INITIAL_BALANCE =
            new BigDecimal("10000.00");

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void benchmark50000TransactionsWithDifferentThreadCounts()
            throws Exception {

        System.out.println("\n========== 50K PERFORMANCE MATRIX ==========");
        System.out.println("Threads,Total,Deposits,Withdrawals,Transfers,Success,Failures,Time(s),TPS");

        int totalSuccessful = 0;

        for (int threadCount : THREAD_COUNTS) {
            totalSuccessful += runBenchmark(threadCount);
        }

        assertEquals(TOTAL_TRANSACTIONS * THREAD_COUNTS.length, totalSuccessful);

        System.out.println("\n========== FINAL RESULT ==========");
        System.out.println("Total transactions: " + totalSuccessful);
        System.out.println("Transactions per configuration: " + TOTAL_TRANSACTIONS);
        System.out.println("Total thread configurations: 1, 5, 10, 20");
        System.out.println("========== BENCHMARK COMPLETED ==========\n");
    }

    private int runBenchmark(int threadCount) throws Exception {

        String runId = UUID.randomUUID()
                .toString().replace("-", "").substring(0, 12);

        String prefix = "BENCH-" + runId + "-";
        String accountPrefix = "B" + runId + "-";
        String email = "benchmark_" + runId + "@test.com";

        Customer customer = null;
        List<Account> accounts = new ArrayList<>();

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        AtomicInteger successful = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();

        try {
            customer = new Customer();
            customer.setName("Performance Benchmark");
            customer.setEmail(email);
            customer.setPhone(
                    String.valueOf(System.nanoTime()).substring(0, 10));

            customer = customerRepository.saveAndFlush(customer);

            for (int i = 0; i < ACCOUNT_COUNT; i++) {
                Account account = new Account();
                account.setAccountNumber(accountPrefix + i);
                account.setBalance(INITIAL_BALANCE);
                account.setStatus("ACTIVE");
                account.setCustomer(customer);

                accounts.add(accountRepository.saveAndFlush(account));
            }

            List<String> accountNumbers = accounts.stream()
                    .map(Account::getAccountNumber)
                    .toList();

            CountDownLatch ready = new CountDownLatch(threadCount);
            CountDownLatch start = new CountDownLatch(1);

            List<Future<?>> futures = new ArrayList<>();

            for (int t = 0; t < threadCount; t++) {

                final int threadNumber = t;

                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();

                    // Each thread receives part of the SAME 50,000-task workload.
                    for (int i = threadNumber;
                         i < TRANSACTIONS_PER_RUN;
                         i += threadCount) {

                        try {
                            if (i < DEPOSIT_COUNT) {

                                int accountIndex = i % ACCOUNT_COUNT;

                                DepositRequest request = new DepositRequest();
                                request.setAccountNumber(
                                        accountNumbers.get(accountIndex));
                                request.setAmount(BigDecimal.ONE);
                                request.setIdempotencyKey(
                                        prefix + "DEP-" + i);

                                transactionService.deposit(request);

                            } else if (i < DEPOSIT_COUNT + WITHDRAWAL_COUNT) {

                                int operationIndex = i - DEPOSIT_COUNT;
                                int accountIndex =
                                        operationIndex % ACCOUNT_COUNT;

                                WithdrawRequest request = new WithdrawRequest();
                                request.setAccountNumber(
                                        accountNumbers.get(accountIndex));
                                request.setAmount(BigDecimal.ONE);
                                request.setIdempotencyKey(
                                        prefix + "WIT-" + operationIndex);

                                transactionService.withdraw(request);

                            } else {

                                int operationIndex =
                                        i - DEPOSIT_COUNT - WITHDRAWAL_COUNT;

                                // First 10 accounts transfer to last 10.
                                int sourceIndex = operationIndex % 10;
                                int destinationIndex = sourceIndex + 10;

                                TransferRequest request = new TransferRequest();
                                request.setSourceAccountNumber(
                                        accountNumbers.get(sourceIndex));
                                request.setDestinationAccountNumber(
                                        accountNumbers.get(destinationIndex));
                                request.setAmount(BigDecimal.ONE);
                                request.setIdempotencyKey(
                                        prefix + "TRF-" + operationIndex);

                                transactionService.transfer(request);
                            }

                            successful.incrementAndGet();

                        } catch (Exception exception) {
                            failed.incrementAndGet();

                            throw new RuntimeException(
                                    "Benchmark transaction failed at index "
                                            + i,
                                    exception);
                        }
                    }

                    return null;
                }));
            }

            if (!ready.await(60, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "Benchmark threads failed to initialize");
            }

            long startTime = System.nanoTime();
            start.countDown();

            for (Future<?> future : futures) {
                future.get(30, TimeUnit.MINUTES);
            }

            long endTime = System.nanoTime();

            double seconds =
                    (endTime - startTime) / 1_000_000_000.0;

            double tps = successful.get() / seconds;

            BigDecimal actualBalance = BigDecimal.ZERO;

            for (Account account : accounts) {
                Account updated = accountRepository
                        .findById(account.getAccountId())
                        .orElseThrow();

                actualBalance = actualBalance.add(updated.getBalance());
            }

            int transactionCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM bank_transaction "
                            + "WHERE idempotency_key LIKE ?",
                    Integer.class,
                    prefix + "%"
            );

            BigDecimal expectedBalance =
                    INITIAL_BALANCE.multiply(
                            BigDecimal.valueOf(ACCOUNT_COUNT));

            // Deposits and withdrawals are equal.
            // Transfers move money but do not change the total.
            assertEquals(TRANSACTIONS_PER_RUN, successful.get());
            assertEquals(0, failed.get());
            assertEquals(TRANSACTIONS_PER_RUN, transactionCount);

            assertEquals(
                    0,
                    expectedBalance.compareTo(actualBalance),
                    "Total account balance mismatch"
            );

            System.out.printf(
                    "%d,%d,%d,%d,%d,%d,%d,%.3f,%.2f%n",
                    threadCount,
                    TRANSACTIONS_PER_RUN,
                    DEPOSIT_COUNT,
                    WITHDRAWAL_COUNT,
                    TRANSFER_COUNT,
                    successful.get(),
                    failed.get(),
                    seconds,
                    tps
            );

            System.out.println(
                    "Verified total balance: " + actualBalance);

            return successful.get();

        } finally {
            executor.shutdownNow();
            executor.awaitTermination(30, TimeUnit.SECONDS);

            // Delete only this benchmark run's records.
            jdbcTemplate.update(
                    "DELETE FROM failed_transaction WHERE transaction_id "
                            + "IN (SELECT transaction_id FROM bank_transaction "
                            + "WHERE idempotency_key LIKE ?)",
                    prefix + "%"
            );

            jdbcTemplate.update(
                    "DELETE FROM transaction_audit WHERE transaction_id "
                            + "IN (SELECT transaction_id FROM bank_transaction "
                            + "WHERE idempotency_key LIKE ?)",
                    prefix + "%"
            );

            jdbcTemplate.update(
                    "DELETE FROM bank_transaction WHERE idempotency_key LIKE ?",
                    prefix + "%"
            );

            jdbcTemplate.update(
                    "DELETE FROM account WHERE account_number LIKE ?",
                    accountPrefix + "%"
            );

            if (customer != null) {
                customerRepository.delete(customer);
            }
        }
    }
}
