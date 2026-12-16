package com.example.docker_compose_rest_spring_boot;

import com.example.docker_compose_rest_spring_boot.dto.DepositRequest;
import com.example.docker_compose_rest_spring_boot.dto.WithdrawRequest;
import com.example.docker_compose_rest_spring_boot.dto.TransferRequest;
import com.example.docker_compose_rest_spring_boot.entity.Account;
import com.example.docker_compose_rest_spring_boot.exception.AccountNotFoundException;
import com.example.docker_compose_rest_spring_boot.exception.InvalidTransactionException;
import com.example.docker_compose_rest_spring_boot.repository.AccountRepository;
import com.example.docker_compose_rest_spring_boot.repository.BankTransactionRepository;
import com.example.docker_compose_rest_spring_boot.service.TransactionLoggingService;
import com.example.docker_compose_rest_spring_boot.service.TransactionService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionValidationTests {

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
        account.setAccountNumber("VALID1001");
        account.setBalance(new BigDecimal("1000.00"));
        account.setStatus("ACTIVE");


    }

    @Test
    void shouldRejectNullDepositRequest() {
        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.deposit(null)
        );
    }

    @Test
    void shouldRejectNullAmount() {
        DepositRequest request = new DepositRequest();
        request.setAccountNumber("VALID1001");
        request.setAmount(null);
        request.setIdempotencyKey("NULL-AMOUNT-001");


        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.deposit(request)
        );
    }

    @Test
    void shouldRejectNegativeAmount() {
        DepositRequest request = new DepositRequest();
        request.setAccountNumber("VALID1001");
        request.setAmount(new BigDecimal("-100.00"));
        request.setIdempotencyKey("NEGATIVE-AMOUNT-001");


        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.deposit(request)
        );
    }

    @Test
    void shouldRejectNonExistingAccount() {
        DepositRequest request = new DepositRequest();
        request.setAccountNumber("MISSING999");
        request.setAmount(new BigDecimal("100.00"));
        request.setIdempotencyKey("INVALID-ACCOUNT-001");


        when(accountRepository.findByAccountNumberWithLock("MISSING999"))
                .thenReturn(Optional.empty());

        assertThrows(
                AccountNotFoundException.class,
                () -> transactionService.deposit(request)
        );
    }

    @Test
    void shouldRejectInactiveAccount() {
        account.setStatus("INACTIVE");

        DepositRequest request = new DepositRequest();
        request.setAccountNumber("VALID1001");
        request.setAmount(new BigDecimal("100.00"));
        request.setIdempotencyKey("INACTIVE-ACCOUNT-001");


        when(accountRepository.findByAccountNumberWithLock("VALID1001"))
                .thenReturn(Optional.of(account));

        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.deposit(request)
        );
    }

    @Test
    void shouldRejectBlankIdempotencyKey() {
        DepositRequest request = new DepositRequest();
        request.setAccountNumber("VALID1001");
        request.setAmount(new BigDecimal("100.00"));
        request.setIdempotencyKey("   ");

        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.deposit(request)
        );
    }

    @Test
    void shouldRejectNullWithdrawalRequest() {
        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.withdraw(null)
        );
    }

    @Test
    void shouldRejectNullTransferAmount() {
        TransferRequest request = new TransferRequest();
        request.setSourceAccountNumber("VALID1001");
        request.setDestinationAccountNumber("VALID2002");
        request.setAmount(null);
        request.setIdempotencyKey("NULL-TRANSFER-AMOUNT-001");

        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.transfer(request)
        );
    }

}
