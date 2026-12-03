
package com.example.docker_compose_rest_spring_boot.service;

import com.example.docker_compose_rest_spring_boot.dto.*;
import com.example.docker_compose_rest_spring_boot.entity.Account;
import com.example.docker_compose_rest_spring_boot.entity.BankTransaction;
import com.example.docker_compose_rest_spring_boot.exception.InsufficientBalanceException;
import com.example.docker_compose_rest_spring_boot.exception.AccountNotFoundException;
import com.example.docker_compose_rest_spring_boot.exception.DuplicateTransactionException;
import com.example.docker_compose_rest_spring_boot.exception.InvalidTransactionException;
import com.example.docker_compose_rest_spring_boot.repository.AccountRepository;
import com.example.docker_compose_rest_spring_boot.repository.BankTransactionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class TransactionService {

    private final AccountRepository accountRepository;
    private final BankTransactionRepository transactionRepository;
    private final TransactionLoggingService loggingService;

    public TransactionService(
            AccountRepository accountRepository,
            BankTransactionRepository transactionRepository,
            TransactionLoggingService loggingService) {

        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.loggingService = loggingService;
    }

    // Validate idempotency key
    private void validateIdempotencyKey(String key) {

        if (key == null || key.isBlank()) {
            throw new InvalidTransactionException(
                    "Idempotency key is required");
        }

        if (transactionRepository.findByIdempotencyKey(key).isPresent()) {
            throw new DuplicateTransactionException(
                    "Duplicate transaction request");
        }
    }

    // Validate idempotency key format without querying the database.
    private void validateIdempotencyKeyFormat(String key) {
        if (key == null || key.isBlank()) {
            throw new InvalidTransactionException("Idempotency key is required");
        }
    }

    // Find and validate an identical transfer replay.
    private BankTransaction findMatchingTransferReplay(
            String key, String sourceAccountNumber,
            String destinationAccountNumber, BigDecimal amount) {

        BankTransaction existing =
                transactionRepository.findByIdempotencyKey(key).orElse(null);

        if (existing == null) {
            return null;
        }

        boolean sameRequest =
                "TRANSFER".equals(existing.getTransactionType())
                && existing.getAmount() != null
                && existing.getAmount().compareTo(amount) == 0
                && existing.getSourceAccount() != null
                && sourceAccountNumber.equals(
                        existing.getSourceAccount().getAccountNumber())
                && existing.getDestinationAccount() != null
                && destinationAccountNumber.equals(
                        existing.getDestinationAccount().getAccountNumber());

        if (!sameRequest) {
            throw new DuplicateTransactionException(
                    "Idempotency key already used for a different request");
        }

        return existing;
    }
    // Find and validate an identical deposit replay.
    private BankTransaction findMatchingDepositReplay(
            String key, String accountNumber, BigDecimal amount) {

        BankTransaction existing =
                transactionRepository.findByIdempotencyKey(key).orElse(null);

        if (existing == null) {
            return null;
        }

        boolean sameRequest =
                "DEPOSIT".equals(existing.getTransactionType())
                && existing.getAmount() != null
                && existing.getAmount().compareTo(amount) == 0
                && existing.getDestinationAccount() != null
                && accountNumber.equals(
                        existing.getDestinationAccount().getAccountNumber());

        if (!sameRequest) {
            throw new DuplicateTransactionException(
                    "Idempotency key was already used for a different request");
        }

        return existing;
    }
    // Find and validate an identical withdrawal replay.
    private BankTransaction findMatchingWithdrawalReplay(
            String key, String accountNumber, BigDecimal amount) {

        BankTransaction existing =
                transactionRepository.findByIdempotencyKey(key).orElse(null);

        if (existing == null) {
            return null;
        }

        boolean sameRequest =
                "WITHDRAWAL".equals(existing.getTransactionType())
                && existing.getAmount() != null
                && existing.getAmount().compareTo(amount) == 0
                && existing.getSourceAccount() != null
                && accountNumber.equals(
                        existing.getSourceAccount().getAccountNumber());

        if (!sameRequest) {
            throw new DuplicateTransactionException(
                    "Idempotency key was already used for a different request");
        }

        return existing;
    }
    // Validate transaction amount
    private void validateAmount(BigDecimal amount) {

        if (amount == null ||
                amount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new InvalidTransactionException(
                    "Amount must be greater than zero");
        }
    }

    // Validate account number
    private void validateAccountNumber(String accountNumber) {

        if (accountNumber == null || accountNumber.isBlank()) {
            throw new InvalidTransactionException(
                    "Account number is required");
        }
    }

    // Get account using pessimistic write lock
    private Account getLockedActiveAccount(String accountNumber) {

        Account account = accountRepository
                .findByAccountNumberWithLock(accountNumber)
                .orElseThrow(() ->
                        new AccountNotFoundException(
                                "Account not found: " + accountNumber));

        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new InvalidTransactionException(
                    "Account is not active: " + accountNumber);
        }

        return account;
    }

    // Record failed transaction independently
    private void recordFailure(String operation, String key, BigDecimal amount, String sourceAccountNumber, String destinationAccountNumber, long startTime, RuntimeException exception) {

        try {

            long duration =
                    (System.nanoTime() - startTime) / 1_000_000;

            loggingService.logFailure(operation, key, amount, sourceAccountNumber, destinationAccountNumber, duration, exception);

        } catch (RuntimeException loggingException) {

            exception.addSuppressed(loggingException);
        }
    }

    // DEPOSIT
    @Transactional
    public BankTransaction deposit(DepositRequest request) {

        long startTime = System.nanoTime();

        try {

            if (request == null) {
                throw new InvalidTransactionException(
                        "Request body is required");
            }

            validateAmount(request.getAmount());
            validateIdempotencyKeyFormat(request.getIdempotencyKey());

            Account account = getLockedActiveAccount(
                    request.getAccountNumber());

            // Return the original transaction for an identical retry.
            BankTransaction replay = findMatchingDepositReplay(
                    request.getIdempotencyKey(),
                    request.getAccountNumber(),
                    request.getAmount());

            if (replay != null) {
                return replay;
            }

            account.setBalance(
                    account.getBalance().add(request.getAmount()));

            accountRepository.save(account);

            BankTransaction transaction = new BankTransaction();

            transaction.setTransactionType("DEPOSIT");
            transaction.setAmount(request.getAmount());
            transaction.setDestinationAccount(account);
            transaction.setStatus("SUCCESS");
            transaction.setIdempotencyKey(
                    request.getIdempotencyKey());

            BankTransaction saved =
                    transactionRepository.saveAndFlush(transaction);

            loggingService.logSuccess(saved.getTransactionId(), "DEPOSIT", null, account.getAccountNumber(), (System.nanoTime() - startTime) / 1_000_000);

            return saved;

        } catch (RuntimeException exception) {

            recordFailure("DEPOSIT", request == null ? null : request.getIdempotencyKey(), request == null ? null : request.getAmount(), null, request == null ? null : request.getAccountNumber(), startTime, exception);

            throw exception;
        }
    }

    // WITHDRAWAL
    @Transactional
    public BankTransaction withdraw(WithdrawRequest request) {

        long startTime = System.nanoTime();

        try {

            if (request == null) {
                throw new InvalidTransactionException(
                        "Request body is required");
            }

            validateAmount(request.getAmount());
            validateIdempotencyKeyFormat(request.getIdempotencyKey());

            Account account = getLockedActiveAccount(
                    request.getAccountNumber());

            // Return the original transaction for an identical retry.
            BankTransaction replay = findMatchingWithdrawalReplay(
                    request.getIdempotencyKey(),
                    request.getAccountNumber(),
                    request.getAmount());

            if (replay != null) {
                return replay;
            }

            if (account.getBalance().compareTo(
                    request.getAmount()) < 0) {

                throw new InsufficientBalanceException(
                        "Insufficient account balance");
            }

            account.setBalance(
                    account.getBalance().subtract(request.getAmount()));

            accountRepository.save(account);

            BankTransaction transaction = new BankTransaction();

            transaction.setTransactionType("WITHDRAWAL");
            transaction.setAmount(request.getAmount());
            transaction.setSourceAccount(account);
            transaction.setStatus("SUCCESS");
            transaction.setIdempotencyKey(
                    request.getIdempotencyKey());

            BankTransaction saved =
                    transactionRepository.saveAndFlush(transaction);

            loggingService.logSuccess(saved.getTransactionId(), "WITHDRAWAL", account.getAccountNumber(), null, (System.nanoTime() - startTime) / 1_000_000);

            return saved;

        } catch (RuntimeException exception) {

            recordFailure("WITHDRAWAL", request == null ? null : request.getIdempotencyKey(), request == null ? null : request.getAmount(), request == null ? null : request.getAccountNumber(), null, startTime, exception);

            throw exception;
        }
    }

    // TRANSFER
    @Transactional
    public BankTransaction transfer(TransferRequest request) {

        long startTime = System.nanoTime();

        try {

            if (request == null) {
                throw new InvalidTransactionException(
                        "Request body is required");
            }

            validateAmount(request.getAmount());
            validateIdempotencyKeyFormat(request.getIdempotencyKey());

            validateAccountNumber(
                    request.getSourceAccountNumber());

            validateAccountNumber(
                    request.getDestinationAccountNumber());

            if (request.getSourceAccountNumber().equals(
                    request.getDestinationAccountNumber())) {

                throw new InvalidTransactionException(
                        "Source and destination must be different");
            }

            // Lock accounts in sorted order to reduce deadlocks
            String firstNumber =
                    request.getSourceAccountNumber().compareTo(
                            request.getDestinationAccountNumber()) < 0
                                    ? request.getSourceAccountNumber()
                                    : request.getDestinationAccountNumber();

            String secondNumber =
                    firstNumber.equals(
                            request.getSourceAccountNumber())
                                    ? request.getDestinationAccountNumber()
                                    : request.getSourceAccountNumber();

            Account first = getLockedActiveAccount(firstNumber);

            Account second = getLockedActiveAccount(secondNumber);

            // Return the original transaction for an identical retry.
            BankTransaction replay = findMatchingTransferReplay(
                    request.getIdempotencyKey(),
                    request.getSourceAccountNumber(),
                    request.getDestinationAccountNumber(),
                    request.getAmount());

            if (replay != null) {
                return replay;
            }

            Account source = first.getAccountNumber().equals(
                    request.getSourceAccountNumber())
                            ? first : second;

            Account destination = first.getAccountNumber().equals(
                    request.getDestinationAccountNumber())
                            ? first : second;

            if (source.getBalance().compareTo(
                    request.getAmount()) < 0) {

                throw new InsufficientBalanceException(
                        "Insufficient account balance");
            }

            source.setBalance(
                    source.getBalance().subtract(request.getAmount()));

            destination.setBalance(
                    destination.getBalance().add(request.getAmount()));

            accountRepository.save(source);
            accountRepository.save(destination);

            BankTransaction transaction = new BankTransaction();

            transaction.setTransactionType("TRANSFER");
            transaction.setAmount(request.getAmount());
            transaction.setSourceAccount(source);
            transaction.setDestinationAccount(destination);
            transaction.setStatus("SUCCESS");
            transaction.setIdempotencyKey(
                    request.getIdempotencyKey());

            BankTransaction saved =
                    transactionRepository.saveAndFlush(transaction);

            loggingService.logSuccess(saved.getTransactionId(), "TRANSFER", source.getAccountNumber(), destination.getAccountNumber(), (System.nanoTime() - startTime) / 1_000_000);

            return saved;

        } catch (RuntimeException exception) {

            recordFailure("TRANSFER", request == null ? null : request.getIdempotencyKey(), request == null ? null : request.getAmount(), request == null ? null : request.getSourceAccountNumber(), request == null ? null : request.getDestinationAccountNumber(), startTime, exception);

            throw exception;
        }
    }

    // TRANSACTION HISTORY
    @Transactional(readOnly = true)
    public List<BankTransaction> getTransactionHistory(Long accountId) {

        if (!accountRepository.existsById(accountId)) {

            throw new AccountNotFoundException(
                    "Account not found: " + accountId);
        }

        return transactionRepository
                .findBySourceAccountAccountIdOrDestinationAccountAccountId(
                        accountId,
                        accountId);
    }
}
