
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

import java.io.BufferedWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class TransactionPerformanceBenchmarkTests {

    private static final int TOTAL_TRANSACTIONS = 50_000;
    private static final int[] THREAD_COUNTS = {1, 5, 10, 20};

    private static final int DEPOSIT_COUNT = 20_000;
    private static final int WITHDRAWAL_COUNT = 20_000;
    private static final int TRANSFER_COUNT = 10_000;

    private static final int TRANSFER_OUT_COUNT = TRANSFER_COUNT / 2;
    private static final int TRANSFER_RETURN_COUNT = TRANSFER_COUNT / 2;

    private static final int ACCOUNT_COUNT = 20;
    private static final int SOURCE_ACCOUNT_COUNT = 10;

    private static final BigDecimal INITIAL_BALANCE =
            new BigDecimal("10000.00");

    private static final BigDecimal TRANSACTION_AMOUNT =
            new BigDecimal("10.00");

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

    // Run only the thread configuration provided in PowerShell.
    // Default configuration is 1 thread.
    int threadCount = Integer.parseInt(
            System.getProperty("benchmark.threads", "1")
    );

    // Allow only the four required configurations.
    if (threadCount != 1
            && threadCount != 5
            && threadCount != 10
            && threadCount != 20) {

        throw new IllegalArgumentException(
                "Invalid thread count: " + threadCount
                        + ". Allowed values are 1, 5, 10, 20."
        );
    }

    System.out.println("\n");
    System.out.println("==========================================");
    System.out.println("       50,000 TRANSACTION BENCHMARK       ");
    System.out.println("==========================================");

    System.out.println("Thread count       : " + threadCount);
    System.out.println("Target attempts    : " + TOTAL_TRANSACTIONS);
    System.out.println("Deposits           : " + DEPOSIT_COUNT);
    System.out.println("Withdrawals        : " + WITHDRAWAL_COUNT);
    System.out.println("Transfers          : " + TRANSFER_COUNT);
    System.out.println("Start time         : "
            + java.time.LocalDateTime.now());

    long overallStart = System.nanoTime();

    // Execute only this thread configuration.
    BenchmarkResult result = runBenchmark(threadCount);

    long overallEnd = System.nanoTime();

    double totalSeconds =
            (overallEnd - overallStart) / 1_000_000_000.0;

    System.out.println("\n");
    System.out.println("==========================================");
    System.out.println("             BENCHMARK SUMMARY            ");
    System.out.println("==========================================");

    System.out.println("Thread count       : " + threadCount);
    System.out.println("Total attempts     : " + result.attempted());
    System.out.println("Successful         : " + result.successful());
    System.out.println("Failed             : " + result.failed());

    System.out.printf(
            "Total elapsed time: %.3f seconds%n",
            totalSeconds
    );

    System.out.println("End time           : "
            + java.time.LocalDateTime.now());

    System.out.println("------------------------------------------");

    if (result.attempted() == TOTAL_TRANSACTIONS) {
        System.out.println("Attempt verification: PASSED");
    } else {
        System.out.println("Attempt verification: FAILED");
    }

    System.out.println("CSV file           : Downloads/benchmark_"
            + threadCount + "_threads.csv");

    System.out.println("Database records   : Preserved");
    System.out.println("==========================================");
    System.out.println("          BENCHMARK RUN COMPLETED         ");
    System.out.println("==========================================\n");
}

    private BenchmarkResult runBenchmark(int threadCount) throws Exception {

        String runId = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);

        String prefix = "BENCH-" + runId + "-";
        String accountPrefix = "B" + runId + "-";
        String email = "benchmark_" + runId + "@test.com";

        List<Account> accounts = new ArrayList<>();

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        AtomicInteger attempted = new AtomicInteger();
        AtomicInteger successful = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();

        AtomicInteger successfulDeposits = new AtomicInteger();
        AtomicInteger successfulWithdrawals = new AtomicInteger();
        AtomicInteger successfulTransfers = new AtomicInteger();

        AtomicInteger loggedErrors = new AtomicInteger();

        try {

            // Create a separate synthetic benchmark customer.
            Customer customer = new Customer();
            customer.setName("Performance Benchmark");
            customer.setEmail(email);
            customer.setPhone(
                    String.valueOf(System.nanoTime()).substring(0, 10)
            );

            customer = customerRepository.saveAndFlush(customer);

            // Create 20 benchmark accounts.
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

            CountDownLatch depositsDone =
                    new CountDownLatch(threadCount);

            CountDownLatch withdrawalsDone =
                    new CountDownLatch(threadCount);

            CountDownLatch outboundTransfersDone =
                    new CountDownLatch(threadCount);

            List<Future<?>> futures = new ArrayList<>();

            for (int t = 0; t < threadCount; t++) {

                final int threadNumber = t;

                futures.add(executor.submit(() -> {

                    ready.countDown();
                    start.await();

                    // PHASE 1: 20,000 deposits.
                    for (int i = threadNumber;
                         i < DEPOSIT_COUNT;
                         i += threadCount) {

                        final int index = i;
                        final int accountIndex =
                                index % SOURCE_ACCOUNT_COUNT;

                        executeOperation(
                                () -> {

                                    DepositRequest request =
                                            new DepositRequest();

                                    request.setAccountNumber(
                                            accountNumbers.get(accountIndex)
                                    );

                                    request.setAmount(TRANSACTION_AMOUNT);

                                    request.setIdempotencyKey(
                                            prefix + "DEP-" + index
                                    );

                                    transactionService.deposit(request);
                                },
                                attempted,
                                successful,
                                failed,
                                successfulDeposits,
                                loggedErrors
                        );
                    }

                    depositsDone.countDown();
                    depositsDone.await();

                    // PHASE 2: 20,000 withdrawals.
                    for (int i = threadNumber;
                         i < WITHDRAWAL_COUNT;
                         i += threadCount) {

                        final int index = i;
                        final int accountIndex =
                                index % SOURCE_ACCOUNT_COUNT;

                        executeOperation(
                                () -> {

                                    WithdrawRequest request =
                                            new WithdrawRequest();

                                    request.setAccountNumber(
                                            accountNumbers.get(accountIndex)
                                    );

                                    request.setAmount(TRANSACTION_AMOUNT);

                                    request.setIdempotencyKey(
                                            prefix + "WIT-" + index
                                    );

                                    transactionService.withdraw(request);
                                },
                                attempted,
                                successful,
                                failed,
                                successfulWithdrawals,
                                loggedErrors
                        );
                    }

                    withdrawalsDone.countDown();
                    withdrawalsDone.await();

                    // PHASE 3: 5,000 outbound transfers.
                    for (int i = threadNumber;
                         i < TRANSFER_OUT_COUNT;
                         i += threadCount) {

                        final int index = i;

                        final int sourceIndex =
                                index % SOURCE_ACCOUNT_COUNT;

                        final int destinationIndex =
                                sourceIndex + SOURCE_ACCOUNT_COUNT;

                        executeOperation(
                                () -> {

                                    TransferRequest request =
                                            new TransferRequest();

                                    request.setSourceAccountNumber(
                                            accountNumbers.get(sourceIndex)
                                    );

                                    request.setDestinationAccountNumber(
                                            accountNumbers.get(destinationIndex)
                                    );

                                    request.setAmount(TRANSACTION_AMOUNT);

                                    request.setIdempotencyKey(
                                            prefix + "TRF-OUT-" + index
                                    );

                                    transactionService.transfer(request);
                                },
                                attempted,
                                successful,
                                failed,
                                successfulTransfers,
                                loggedErrors
                        );
                    }

                    outboundTransfersDone.countDown();
                    outboundTransfersDone.await();

                    // PHASE 4: 5,000 reverse transfers.
                    for (int i = threadNumber;
                         i < TRANSFER_RETURN_COUNT;
                         i += threadCount) {

                        final int index = i;

                        final int sourceIndex =
                                index % SOURCE_ACCOUNT_COUNT
                                        + SOURCE_ACCOUNT_COUNT;

                        final int destinationIndex =
                                index % SOURCE_ACCOUNT_COUNT;

                        executeOperation(
                                () -> {

                                    TransferRequest request =
                                            new TransferRequest();

                                    request.setSourceAccountNumber(
                                            accountNumbers.get(sourceIndex)
                                    );

                                    request.setDestinationAccountNumber(
                                            accountNumbers.get(destinationIndex)
                                    );

                                    request.setAmount(TRANSACTION_AMOUNT);

                                    request.setIdempotencyKey(
                                            prefix + "TRF-RETURN-" + index
                                    );

                                    transactionService.transfer(request);
                                },
                                attempted,
                                successful,
                                failed,
                                successfulTransfers,
                                loggedErrors
                        );
                    }

                    return null;
                }));
            }

            if (!ready.await(60, TimeUnit.SECONDS)) {

                throw new IllegalStateException(
                        "Benchmark workers failed to initialize"
                );
            }

            long startTime = System.nanoTime();

            start.countDown();

            for (Future<?> future : futures) {
                future.get(30, TimeUnit.MINUTES);
            }

            long endTime = System.nanoTime();

            double seconds =
                    (endTime - startTime) / 1_000_000_000.0;

            double attemptTps = attempted.get() / seconds;
            double successTps = successful.get() / seconds;

            // Verify combined account balance.
            BigDecimal actualBalance = BigDecimal.ZERO;

            for (Account account : accounts) {

                Account updated = accountRepository
                        .findById(account.getAccountId())
                        .orElseThrow();

                actualBalance =
                        actualBalance.add(updated.getBalance());
            }

            Integer transactionCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM bank_transaction "
                            + "WHERE idempotency_key LIKE ?",
                    Integer.class,
                    prefix + "%"
            );

            Integer failureLogCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM failed_transaction "
                            + "WHERE request_key LIKE ?",
                    Integer.class,
                    prefix + "%"
            );

            BigDecimal expectedBalance =
                    INITIAL_BALANCE.multiply(
                            BigDecimal.valueOf(ACCOUNT_COUNT)
                    ).add(
                            TRANSACTION_AMOUNT.multiply(
                                    BigDecimal.valueOf(
                                            successfulDeposits.get()
                                                    - successfulWithdrawals.get()
                                    )
                            )
                    );

            // Verify every scheduled operation was attempted.
            assertEquals(
                    TOTAL_TRANSACTIONS,
                    attempted.get()
            );

            // Every attempt must be successful or failed.
            assertEquals(
                    attempted.get(),
                    successful.get() + failed.get()
            );

            // Successful operations must have transaction records.
            assertEquals(
                    successful.get(),
                    transactionCount
            );

            // Transfers must conserve total money.
            assertEquals(
                    0,
                    expectedBalance.compareTo(actualBalance),
                    "Total account balance mismatch"
            );

            System.out.printf(
                    "%d,%d,%d,%d,%d,%d,%d,%d,%.3f,%.2f,%.2f%n",
                    threadCount,
                    attempted.get(),
                    DEPOSIT_COUNT,
                    WITHDRAWAL_COUNT,
                    TRANSFER_COUNT,
                    successful.get(),
                    failed.get(),
                    failureLogCount == null ? 0 : failureLogCount,
                    seconds,
                    attemptTps,
                    successTps
            );

            System.out.println(
                    "Successful deposits: " + successfulDeposits.get()
                    + " | withdrawals: " + successfulWithdrawals.get()
                    + " | transfers: " + successfulTransfers.get()
            );

            System.out.println(
                    "Verified total balance: " + actualBalance
                    + " | Expected: " + expectedBalance
            );

            // Save this configuration's benchmark result to Downloads.
            appendBenchmarkCsv(
                    threadCount,
                    attempted.get(),
                    successfulDeposits.get(),
                    successfulWithdrawals.get(),
                    successfulTransfers.get(),
                    successful.get(),
                    failed.get(),
                    failureLogCount == null ? 0 : failureLogCount,
                    seconds,
                    attemptTps,
                    successTps
            );

            return new BenchmarkResult(
                    attempted.get(),
                    successful.get(),
                    failed.get()
            );

        } finally {

            // IMPORTANT: Preserve all benchmark data.
            // No database DELETE or cleanup is performed here.
            executor.shutdown();

            if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }

            System.out.println(
                    "Benchmark data preserved for thread count: "
                            + threadCount
            );
        }
    }

    private void appendBenchmarkCsv(
            int threadCount,
            int attempts,
            int deposits,
            int withdrawals,
            int transfers,
            int successful,
            int failed,
            int failureLogs,
            double seconds,
            double attemptTps,
            double successTps) throws Exception {

        Path downloads = Path.of(
                System.getProperty("user.home"),
                "Downloads"
        );

        Files.createDirectories(downloads);

        Path csvFile = downloads.resolve(
                "benchmark_" + threadCount + "_threads.csv"
        );

        boolean writeHeader =
                !Files.exists(csvFile) || Files.size(csvFile) == 0;

        try (BufferedWriter writer = Files.newBufferedWriter(
                csvFile,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND)) {

            if (writeHeader) {

                writer.write(
                        "Threads,Attempts,Deposits,Withdrawals,Transfers,"
                        + "Success,Failures,FailureLogs,TimeSeconds,"
                        + "AttemptTPS,SuccessTPS"
                );

                writer.newLine();
            }

            writer.write(String.format(
                    java.util.Locale.US,
                    "%d,%d,%d,%d,%d,%d,%d,%d,%.3f,%.2f,%.2f",
                    threadCount,
                    attempts,
                    deposits,
                    withdrawals,
                    transfers,
                    successful,
                    failed,
                    failureLogs,
                    seconds,
                    attemptTps,
                    successTps
            ));

            writer.newLine();
        }

        System.out.println(
                "CSV saved: " + csvFile.toAbsolutePath()
        );
    }

    private void executeOperation(
            Runnable operation,
            AtomicInteger attempted,
            AtomicInteger successful,
            AtomicInteger failed,
            AtomicInteger operationSuccessCount,
            AtomicInteger loggedErrors) {

        attempted.incrementAndGet();

        try {

            operation.run();

            successful.incrementAndGet();
            operationSuccessCount.incrementAndGet();

        } catch (Exception exception) {

            failed.incrementAndGet();

            // Print only the first five errors.
            if (loggedErrors.getAndIncrement() < 5) {

                System.err.println(
                        "Benchmark operation failed: "
                                + exception.getClass().getSimpleName()
                                + " - "
                                + exception.getMessage()
                );
            }
        }
    }

    private record BenchmarkResult(
            int attempted,
            int successful,
            int failed) {
    }
}
