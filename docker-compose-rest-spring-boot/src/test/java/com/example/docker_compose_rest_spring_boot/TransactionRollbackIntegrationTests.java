package com.example.docker_compose_rest_spring_boot;

import com.example.docker_compose_rest_spring_boot.dto.DepositRequest;
import com.example.docker_compose_rest_spring_boot.dto.WithdrawRequest;
import com.example.docker_compose_rest_spring_boot.dto.TransferRequest;
import com.example.docker_compose_rest_spring_boot.entity.Account;
import com.example.docker_compose_rest_spring_boot.entity.Customer;
import com.example.docker_compose_rest_spring_boot.repository.AccountRepository;
import com.example.docker_compose_rest_spring_boot.repository.CustomerRepository;
import com.example.docker_compose_rest_spring_boot.service.TransactionLoggingService;
import com.example.docker_compose_rest_spring_boot.service.TransactionService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
class TransactionRollbackIntegrationTests {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private TransactionLoggingService loggingService;

    private Customer createCustomer() {
        String unique = UUID.randomUUID().toString().replace("-", "");

        Customer customer = new Customer();
        customer.setName("Rollback Test");
        customer.setEmail("rollback_" + unique + "@test.com");
        customer.setPhone(String.valueOf(System.nanoTime()));

        return customerRepository.saveAndFlush(customer);
    }

    private Account createAccount(Customer customer, String prefix,
                                  String balance) {
        Account account = new Account();
        account.setAccountNumber(prefix + UUID.randomUUID()
                .toString().replace("-", "").substring(0, 12));
        account.setBalance(new BigDecimal(balance));
        account.setStatus("ACTIVE");
        account.setCustomer(customer);

        return accountRepository.saveAndFlush(account);
    }

    private void forceSuccessLoggingFailure() {
        doThrow(new RuntimeException("SIMULATED_LOGGING_FAILURE"))
                .when(loggingService)
                .logSuccess(anyString(), anyString(),
                        any(), any(), anyLong());
    }

    private void verifyFailureWasPersisted(String requestKey) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM failed_transaction WHERE request_key = ?",
                Integer.class,
                requestKey
        );

        assertEquals(1, count,
                "Failure must be independently persisted using REQUIRES_NEW");
    }

    private void cleanup(String requestKey, Account... accounts) {
        Set<String> transactionIds = new LinkedHashSet<>();

        for (Account account : accounts) {
            if (account != null && account.getAccountId() != null) {
                List<String> ids = jdbcTemplate.query(
                        "SELECT transaction_id FROM bank_transaction " +
                        "WHERE source_account_id = ? " +
                        "OR destination_account_id = ?",
                        (rs, rowNum) -> rs.getString("transaction_id"),
                        account.getAccountId(),
                        account.getAccountId()
                );

                transactionIds.addAll(ids);
            }
        }

        for (String transactionId : transactionIds) {
            jdbcTemplate.update(
                    "DELETE FROM transaction_audit WHERE transaction_id = ?",
                    transactionId
            );

            jdbcTemplate.update(
                    "DELETE FROM failed_transaction WHERE transaction_id = ?",
                    transactionId
            );

            jdbcTemplate.update(
                    "DELETE FROM bank_transaction WHERE transaction_id = ?",
                    transactionId
            );
        }

        for (Account account : accounts) {
            if (account != null && account.getAccountId() != null) {
                accountRepository.deleteById(account.getAccountId());
            }
        }
    }

    @Test
    void depositShouldRollbackWhenSuccessLoggingFails() {
        Customer customer = createCustomer();
        Account account = createAccount(customer, "RBDEP", "1000.00");
        String key = "ROLLBACK-DEPOSIT-" + UUID.randomUUID();

        try {
            forceSuccessLoggingFailure();

            DepositRequest request = new DepositRequest();
            request.setAccountNumber(account.getAccountNumber());
            request.setAmount(new BigDecimal("200.00"));
            request.setIdempotencyKey(key);

            assertThrows(RuntimeException.class,
                    () -> transactionService.deposit(request));

            Account updated = accountRepository.findById(account.getAccountId())
                    .orElseThrow();

            assertEquals(0,
                    new BigDecimal("1000.00").compareTo(updated.getBalance()),
                    "Deposit balance change must roll back");

            verifyFailureWasPersisted(key);
            System.out.println("DEPOSIT ROLLBACK TEST PASSED");

        } finally {
            cleanup(key, account);
            customerRepository.deleteById(customer.getCustomerId());
        }
    }

    @Test
    void withdrawalShouldRollbackWhenSuccessLoggingFails() {
        Customer customer = createCustomer();
        Account account = createAccount(customer, "RBWDR", "1000.00");
        String key = "ROLLBACK-WITHDRAW-" + UUID.randomUUID();

        try {
            forceSuccessLoggingFailure();

            WithdrawRequest request = new WithdrawRequest();
            request.setAccountNumber(account.getAccountNumber());
            request.setAmount(new BigDecimal("200.00"));
            request.setIdempotencyKey(key);

            assertThrows(RuntimeException.class,
                    () -> transactionService.withdraw(request));

            Account updated = accountRepository.findById(account.getAccountId())
                    .orElseThrow();

            assertEquals(0,
                    new BigDecimal("1000.00").compareTo(updated.getBalance()),
                    "Withdrawal balance change must roll back");

            verifyFailureWasPersisted(key);
            System.out.println("WITHDRAWAL ROLLBACK TEST PASSED");

        } finally {
            cleanup(key, account);
            customerRepository.deleteById(customer.getCustomerId());
        }
    }

    @Test
    void transferShouldRollbackBothAccountsWhenSuccessLoggingFails() {
        Customer customer = createCustomer();
        Account source = createAccount(customer, "RBSRC", "1000.00");
        Account destination = createAccount(customer, "RBDEST", "500.00");
        String key = "ROLLBACK-TRANSFER-" + UUID.randomUUID();

        try {
            forceSuccessLoggingFailure();

            TransferRequest request = new TransferRequest();
            request.setSourceAccountNumber(source.getAccountNumber());
            request.setDestinationAccountNumber(destination.getAccountNumber());
            request.setAmount(new BigDecimal("300.00"));
            request.setIdempotencyKey(key);

            assertThrows(RuntimeException.class,
                    () -> transactionService.transfer(request));

            Account updatedSource = accountRepository
                    .findById(source.getAccountId()).orElseThrow();

            Account updatedDestination = accountRepository
                    .findById(destination.getAccountId()).orElseThrow();

            assertEquals(0,
                    new BigDecimal("1000.00").compareTo(updatedSource.getBalance()),
                    "Source account debit must roll back");

            assertEquals(0,
                    new BigDecimal("500.00").compareTo(updatedDestination.getBalance()),
                    "Destination account credit must roll back");

            verifyFailureWasPersisted(key);
            System.out.println("TRANSFER ROLLBACK TEST PASSED");

        } finally {
            cleanup(key, source, destination);
            customerRepository.deleteById(customer.getCustomerId());
        }
    }
}