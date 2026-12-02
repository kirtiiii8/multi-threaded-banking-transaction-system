package com.example.docker_compose_rest_spring_boot.controller;

import com.example.docker_compose_rest_spring_boot.entity.Account;
import com.example.docker_compose_rest_spring_boot.repository.AccountRepository;
import com.example.docker_compose_rest_spring_boot.security.AuthenticatedUser;
import com.example.docker_compose_rest_spring_boot.service.AccountService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;
    private final AccountRepository accountRepository;

    public AccountController(
            AccountService accountService,
            AccountRepository accountRepository
    ) {
        this.accountService = accountService;
        this.accountRepository = accountRepository;
    }

    @PostMapping("/{customerId}")
    public Account createAccount(
            @PathVariable Long customerId,
            @RequestParam BigDecimal initialBalance
    ) {
        return accountService.createAccount(customerId, initialBalance);
    }

    @GetMapping("/me")
    public List<Account> getMyAccounts(
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return accountRepository.findAllByCustomerCustomerId(user.customerId());
    }

    @GetMapping("/{accountNumber}")
    public Account getAccount(@PathVariable String accountNumber) {
        return accountService.getAccount(accountNumber);
    }

    @GetMapping
    public List<Account> getAllAccounts() {
        return accountService.getAllAccounts();
    }
    @PatchMapping("/{accountId}/status")
public Map<String, Object> updateAccountStatus(
        @PathVariable Long accountId,
        @RequestBody Map<String, String> request,
        @AuthenticationPrincipal AuthenticatedUser user) {

    if (user == null || !"ADMIN".equalsIgnoreCase(user.role())) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only admin can update account status"
        );
    }

    Account updated = accountService.updateAccountStatus(
            accountId,
            request.get("status")
    );

    return Map.of(
            "message", "Account status updated successfully",
            "accountId", updated.getAccountId(),
            "accountNumber", updated.getAccountNumber(),
            "status", updated.getStatus()
    );
}
}
