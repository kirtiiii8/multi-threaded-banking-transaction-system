package com.example.docker_compose_rest_spring_boot.controller;

import com.example.docker_compose_rest_spring_boot.dto.*;
import com.example.docker_compose_rest_spring_boot.entity.BankTransaction;
import com.example.docker_compose_rest_spring_boot.entity.FailedTransaction;
import com.example.docker_compose_rest_spring_boot.exception.FailureDetails;
import com.example.docker_compose_rest_spring_boot.repository.AccountRepository;
import com.example.docker_compose_rest_spring_boot.repository.BankTransactionRepository;
import com.example.docker_compose_rest_spring_boot.repository.FailedTransactionRepository;
import com.example.docker_compose_rest_spring_boot.security.AuthenticatedUser;
import com.example.docker_compose_rest_spring_boot.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.ArrayList;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;
    private final FailedTransactionRepository failedTransactionRepository;
    private final BankTransactionRepository bankTransactionRepository;
    private final AccountRepository accountRepository;

    public TransactionController(
            TransactionService transactionService,
            FailedTransactionRepository failedTransactionRepository,
            BankTransactionRepository bankTransactionRepository,
            AccountRepository accountRepository) {

        this.transactionService = transactionService;
        this.failedTransactionRepository = failedTransactionRepository;
        this.bankTransactionRepository = bankTransactionRepository;
        this.accountRepository = accountRepository;
    }

    private void verifyCustomerOwnsAccount(
            AuthenticatedUser user, String accountNumber) {

        if ("CUSTOMER".equals(user.role())
                && !accountRepository.existsByAccountNumberAndCustomerCustomerId(
                        accountNumber, user.customerId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to access this account"
            );
        }
    }

    @PostMapping("/deposit")
    public BankTransaction deposit(
            @Valid @RequestBody DepositRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {

        verifyCustomerOwnsAccount(user, request.getAccountNumber());
        return transactionService.deposit(request);
    }

    @PostMapping("/withdraw")
    public BankTransaction withdraw(
            @Valid @RequestBody WithdrawRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {

        verifyCustomerOwnsAccount(user, request.getAccountNumber());
        return transactionService.withdraw(request);
    }

    @PostMapping("/transfer")
    public BankTransaction transfer(
            @Valid @RequestBody TransferRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {

        verifyCustomerOwnsAccount(user, request.getSourceAccountNumber());
        return transactionService.transfer(request);
    }

    @GetMapping("/history/{accountId}")
    public List<BankTransaction> getHistory(
            @PathVariable Long accountId,
            @AuthenticationPrincipal AuthenticatedUser user) {

        if ("CUSTOMER".equals(user.role())
                && !accountRepository.existsByAccountIdAndCustomerCustomerId(
                        accountId, user.customerId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to view this account history"
            );
        }

        return transactionService.getTransactionHistory(accountId);
    }

    @GetMapping("/dashboard-summary")
    public Map<String, Object> getDashboardSummary() {

        List<BankTransaction> recentTransactions =
                bankTransactionRepository
                        .findTop10ByStatusOrderByCreatedAtDesc("SUCCESS");

        long totalCount =
                bankTransactionRepository.countByStatus("SUCCESS");

        return Map.of(
                "totalCount", totalCount,
                "transactions", recentTransactions
        );
    }

    @GetMapping("/successful")
    public Map<String, Object> getSuccessfulTransactions() {

        List<BankTransaction> transactions =
                bankTransactionRepository.findByStatusOrderByCreatedAtDesc("SUCCESS");

        long totalCount =
                bankTransactionRepository.countByStatus("SUCCESS");

        return Map.of(
                "totalCount", totalCount,
                "transactions", transactions
        );
    }

    @GetMapping("/failed")
    public List<Map<String, Object>> getFailedTransactions() {

        List<FailedTransaction> failures =
                failedTransactionRepository.findAll();

        List<Map<String, Object>> response = new ArrayList<>();

        for (FailedTransaction failure : failures) {
            Map<String, Object> item = new LinkedHashMap<>();

            item.put("transactionId", failure.getTransactionId());
            item.put("reason", FailureDetails.customerMessageFromStored(
                    failure.getErrorCategory(),
                    failure.getReason()
            ));
            item.put("failedAt", failure.getFailedAt());

            response.add(item);
        }

        return response;
    }
}

