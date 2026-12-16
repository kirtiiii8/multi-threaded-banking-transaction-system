
package com.example.docker_compose_rest_spring_boot;

import com.example.docker_compose_rest_spring_boot.dto.*;
import com.example.docker_compose_rest_spring_boot.entity.*;
import com.example.docker_compose_rest_spring_boot.exception.InsufficientBalanceException;
import com.example.docker_compose_rest_spring_boot.exception.DuplicateTransactionException;
import com.example.docker_compose_rest_spring_boot.exception.InvalidTransactionException;
import com.example.docker_compose_rest_spring_boot.repository.*;
import com.example.docker_compose_rest_spring_boot.service.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
class TransactionServiceTests {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private BankTransactionRepository transactionRepository;

    @Mock
    private TransactionLoggingService loggingService;

    @InjectMocks
    private TransactionService transactionService;

    private Account account;

    @BeforeEach
    void setUp() {
        account = new Account();
        account.setAccountId(1L);
        account.setAccountNumber("TEST1001");
        account.setBalance(new BigDecimal("1000.00"));
        account.setStatus("ACTIVE");

        when(transactionRepository.saveAndFlush(any(BankTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void depositShouldIncreaseBalance() {
        when(transactionRepository.findByIdempotencyKey("deposit-001"))
                .thenReturn(Optional.empty());
        when(accountRepository.findByAccountNumberWithLock("TEST1001"))
                .thenReturn(Optional.of(account));

        DepositRequest request = new DepositRequest();
        request.setAccountNumber("TEST1001");
        request.setAmount(new BigDecimal("200.00"));
        request.setIdempotencyKey("deposit-001");

        BankTransaction result = transactionService.deposit(request);

        assertEquals(new BigDecimal("1200.00"), account.getBalance());
        assertEquals("DEPOSIT", result.getTransactionType());
        assertEquals("SUCCESS", result.getStatus());

        verify(loggingService).logSuccess(
                any(), eq("DEPOSIT"), isNull(), eq("TEST1001"), anyLong());
    }

    @Test
    void withdrawalShouldDecreaseBalance() {
        when(transactionRepository.findByIdempotencyKey("withdraw-001"))
                .thenReturn(Optional.empty());
        when(accountRepository.findByAccountNumberWithLock("TEST1001"))
                .thenReturn(Optional.of(account));

        WithdrawRequest request = new WithdrawRequest();
        request.setAccountNumber("TEST1001");
        request.setAmount(new BigDecimal("300.00"));
        request.setIdempotencyKey("withdraw-001");

        BankTransaction result = transactionService.withdraw(request);

        assertEquals(new BigDecimal("700.00"), account.getBalance());
        assertEquals("WITHDRAWAL", result.getTransactionType());
        assertEquals("SUCCESS", result.getStatus());
    }

    @Test
    void withdrawalShouldRejectInsufficientBalance() {
        when(transactionRepository.findByIdempotencyKey("withdraw-002"))
                .thenReturn(Optional.empty());
        when(accountRepository.findByAccountNumberWithLock("TEST1001"))
                .thenReturn(Optional.of(account));

        WithdrawRequest request = new WithdrawRequest();
        request.setAccountNumber("TEST1001");
        request.setAmount(new BigDecimal("5000.00"));
        request.setIdempotencyKey("withdraw-002");

        assertThrows(
                InsufficientBalanceException.class,
                () -> transactionService.withdraw(request)
        );

        assertEquals(new BigDecimal("1000.00"), account.getBalance());

        verify(loggingService).logFailure(
                eq("WITHDRAWAL"),
                eq("withdraw-002"),
                eq(new BigDecimal("5000.00")),
                eq("TEST1001"),
                isNull(),
                anyLong(),
                any(RuntimeException.class)
        );

        verify(transactionRepository, never())
                .saveAndFlush(any(BankTransaction.class));
    }

    @Test
    void duplicateIdempotencyKeyShouldBeRejected() {
        when(transactionRepository.findByIdempotencyKey("duplicate-001"))
                .thenReturn(Optional.of(new BankTransaction()));
        when(accountRepository.findByAccountNumberWithLock("TEST1001"))
                .thenReturn(Optional.of(account));

        DepositRequest request = new DepositRequest();
        request.setAccountNumber("TEST1001");
        request.setAmount(new BigDecimal("100.00"));
        request.setIdempotencyKey("duplicate-001");

        assertThrows(
                DuplicateTransactionException.class,
                () -> transactionService.deposit(request)
        );

        assertEquals(new BigDecimal("1000.00"), account.getBalance());

        verify(accountRepository)
                .findByAccountNumberWithLock("TEST1001");
    }

    @Test
    void transferShouldRejectMissingSourceAccount() {
        TransferRequest request = new TransferRequest();
        request.setSourceAccountNumber(null);
        request.setDestinationAccountNumber("TEST2002");
        request.setAmount(new BigDecimal("100.00"));
        request.setIdempotencyKey("transfer-001");

        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.transfer(request)
        );

        verify(accountRepository, never())
                .findByAccountNumberWithLock(any());
    }

    @Test
    void transferShouldRejectSameSourceAndDestination() {
        TransferRequest request = new TransferRequest();
        request.setSourceAccountNumber("TEST1001");
        request.setDestinationAccountNumber("TEST1001");
        request.setAmount(new BigDecimal("100.00"));
        request.setIdempotencyKey("transfer-002");

        when(transactionRepository.findByIdempotencyKey("transfer-002"))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.transfer(request)
        );

        verify(accountRepository, never())
                .findByAccountNumberWithLock(any());
    }

    @Test
    void transferShouldMoveMoneyBetweenAccountsSuccessfully() {
        Account destination = new Account();
        destination.setAccountId(2L);
        destination.setAccountNumber("TEST2002");
        destination.setBalance(new BigDecimal("500.00"));
        destination.setStatus("ACTIVE");

        when(transactionRepository.findByIdempotencyKey("transfer-003"))
                .thenReturn(Optional.empty());

        when(accountRepository.findByAccountNumberWithLock("TEST1001"))
                .thenReturn(Optional.of(account));

        when(accountRepository.findByAccountNumberWithLock("TEST2002"))
                .thenReturn(Optional.of(destination));

        TransferRequest request = new TransferRequest();
        request.setSourceAccountNumber("TEST1001");
        request.setDestinationAccountNumber("TEST2002");
        request.setAmount(new BigDecimal("250.00"));
        request.setIdempotencyKey("transfer-003");

        BankTransaction result = transactionService.transfer(request);

        assertEquals(new BigDecimal("750.00"), account.getBalance());
        assertEquals(new BigDecimal("750.00"), destination.getBalance());

        assertEquals("TRANSFER", result.getTransactionType());
        assertEquals("SUCCESS", result.getStatus());
        assertEquals(new BigDecimal("250.00"), result.getAmount());
        assertEquals(account, result.getSourceAccount());
        assertEquals(destination, result.getDestinationAccount());

        verify(accountRepository).save(account);
        verify(accountRepository).save(destination);

        verify(loggingService).logSuccess(
                any(), eq("TRANSFER"),
                eq("TEST1001"), eq("TEST2002"), anyLong());
    }

    @Test
    void depositShouldRejectNullRequest() {
        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.deposit(null)
        );

        verify(accountRepository, never())
                .findByAccountNumberWithLock(any());
    }

    @Test
    void depositShouldRejectZeroAmount() {
        DepositRequest request = new DepositRequest();
        request.setAccountNumber("TEST1001");
        request.setAmount(BigDecimal.ZERO);
        request.setIdempotencyKey("deposit-zero-001");

        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.deposit(request)
        );

        assertEquals(new BigDecimal("1000.00"), account.getBalance());

        verify(accountRepository, never())
                .findByAccountNumberWithLock(any());

        verify(transactionRepository, never())
                .saveAndFlush(any(BankTransaction.class));
    }

    @Test
    void depositShouldRejectInactiveAccount() {
        account.setStatus("INACTIVE");

        when(accountRepository.findByAccountNumberWithLock("TEST1001"))
                .thenReturn(Optional.of(account));

        DepositRequest request = new DepositRequest();
        request.setAccountNumber("TEST1001");
        request.setAmount(new BigDecimal("100.00"));
        request.setIdempotencyKey("deposit-inactive-001");

        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.deposit(request)
        );

        assertEquals(new BigDecimal("1000.00"), account.getBalance());

        verify(transactionRepository, never())
                .saveAndFlush(any(BankTransaction.class));
    }

    @Test
    void identicalDepositRetryShouldReturnOriginalTransaction() {
        BankTransaction existing = new BankTransaction();
        existing.setTransactionType("DEPOSIT");
        existing.setAmount(new BigDecimal("200.00"));
        existing.setDestinationAccount(account);
        existing.setStatus("SUCCESS");

        when(accountRepository.findByAccountNumberWithLock("TEST1001"))
                .thenReturn(Optional.of(account));

        when(transactionRepository.findByIdempotencyKey("deposit-retry-001"))
                .thenReturn(Optional.of(existing));

        DepositRequest request = new DepositRequest();
        request.setAccountNumber("TEST1001");
        request.setAmount(new BigDecimal("200.00"));
        request.setIdempotencyKey("deposit-retry-001");

        BankTransaction result = transactionService.deposit(request);

        assertSame(existing, result);
        assertEquals(new BigDecimal("1000.00"), account.getBalance());

        verify(transactionRepository, never())
                .saveAndFlush(any(BankTransaction.class));

        verify(accountRepository, never())
                .save(any(Account.class));
    }


    @Test
    void withdrawalShouldRejectNullRequest() {
        assertThrows(InvalidTransactionException.class,
                () -> transactionService.withdraw(null));
        verify(accountRepository, never()).findByAccountNumberWithLock(any());
    }

    @Test
    void withdrawalShouldRejectZeroAmount() {
        WithdrawRequest request = new WithdrawRequest();
        request.setAccountNumber("TEST1001");
        request.setAmount(BigDecimal.ZERO);
        request.setIdempotencyKey("withdraw-zero-001");

        assertThrows(InvalidTransactionException.class,
                () -> transactionService.withdraw(request));
        assertEquals(new BigDecimal("1000.00"), account.getBalance());
        verify(accountRepository, never()).findByAccountNumberWithLock(any());
    }

    @Test
    void transferShouldRejectNullRequest() {
        assertThrows(InvalidTransactionException.class,
                () -> transactionService.transfer(null));
        verify(accountRepository, never()).findByAccountNumberWithLock(any());
    }

    @Test
    void transferShouldRejectInsufficientBalance() {
        Account destination = new Account();
        destination.setAccountId(2L);
        destination.setAccountNumber("TEST2002");
        destination.setBalance(new BigDecimal("500.00"));
        destination.setStatus("ACTIVE");

        when(transactionRepository.findByIdempotencyKey("transfer-insufficient-001"))
                .thenReturn(Optional.empty());
        when(accountRepository.findByAccountNumberWithLock("TEST1001"))
                .thenReturn(Optional.of(account));
        when(accountRepository.findByAccountNumberWithLock("TEST2002"))
                .thenReturn(Optional.of(destination));

        TransferRequest request = new TransferRequest();
        request.setSourceAccountNumber("TEST1001");
        request.setDestinationAccountNumber("TEST2002");
        request.setAmount(new BigDecimal("5000.00"));
        request.setIdempotencyKey("transfer-insufficient-001");

        assertThrows(InsufficientBalanceException.class,
                () -> transactionService.transfer(request));

        assertEquals(new BigDecimal("1000.00"), account.getBalance());
        assertEquals(new BigDecimal("500.00"), destination.getBalance());
        verify(transactionRepository, never()).saveAndFlush(any(BankTransaction.class));
    }
}
