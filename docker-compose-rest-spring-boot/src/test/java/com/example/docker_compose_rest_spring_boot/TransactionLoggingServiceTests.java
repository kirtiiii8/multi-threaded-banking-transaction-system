
package com.example.docker_compose_rest_spring_boot;

import com.example.docker_compose_rest_spring_boot.entity.*;
import com.example.docker_compose_rest_spring_boot.exception.InsufficientBalanceException;
import com.example.docker_compose_rest_spring_boot.repository.*;
import com.example.docker_compose_rest_spring_boot.service.TransactionLoggingService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionLoggingServiceTests {

    @Mock
    private BankTransactionRepository bankTransactionRepository;

    @Mock
    private TransactionAuditRepository auditRepository;

    @Mock
    private FailedTransactionRepository failedRepository;

    @InjectMocks
    private TransactionLoggingService loggingService;

    @Test
    void shouldSaveSuccessfulTransactionAudit() {

        loggingService.logSuccess(
                "TXN-TEST-001",
                "DEPOSIT",
                null,
                "TEST1001",
                120L
        );

        ArgumentCaptor<TransactionAudit> captor =
                ArgumentCaptor.forClass(TransactionAudit.class);

        verify(auditRepository).save(captor.capture());

        TransactionAudit audit = captor.getValue();

        assertEquals("TXN-TEST-001", audit.getTransactionId());
        assertEquals("DEPOSIT", audit.getOperation());
        assertEquals("SUCCESS", audit.getResult());
        assertNull(audit.getSourceAccountNumber());
        assertEquals("TEST1001", audit.getDestinationAccountNumber());
        assertEquals(120L, audit.getDurationMs());
        assertNotNull(audit.getThreadName());

        verifyNoInteractions(bankTransactionRepository);
        verifyNoInteractions(failedRepository);
    }

    @Test
    void shouldSaveFailedTransactionAndAuditRecord() {

        when(bankTransactionRepository.saveAndFlush(
                any(BankTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        loggingService.logFailure(
                "WITHDRAWAL",
                "WITHDRAW-TEST-001",
                new BigDecimal("5000.00"),
                "TEST1001",
                null,
                150L,
                new InsufficientBalanceException("Insufficient balance")
        );

        ArgumentCaptor<BankTransaction> transactionCaptor =
                ArgumentCaptor.forClass(BankTransaction.class);

        verify(bankTransactionRepository)
                .saveAndFlush(transactionCaptor.capture());

        BankTransaction failedTransaction =
                transactionCaptor.getValue();

        assertEquals("WITHDRAWAL", failedTransaction.getTransactionType());
        assertEquals(new BigDecimal("5000.00"), failedTransaction.getAmount());
        assertEquals("FAILED", failedTransaction.getStatus());
        assertTrue(failedTransaction.getIdempotencyKey()
                .startsWith("FAILURE-"));

        ArgumentCaptor<TransactionAudit> auditCaptor =
                ArgumentCaptor.forClass(TransactionAudit.class);

        verify(auditRepository).save(auditCaptor.capture());

        TransactionAudit audit = auditCaptor.getValue();

        assertEquals("WITHDRAWAL", audit.getOperation());
        assertEquals("FAILED", audit.getResult());
        assertEquals("TEST1001", audit.getSourceAccountNumber());
        assertNull(audit.getDestinationAccountNumber());
        assertEquals(150L, audit.getDurationMs());
        assertEquals("INSUFFICIENT_BALANCE", audit.getErrorCategory());
        assertNotNull(audit.getThreadName());

        verify(failedRepository).save(any(FailedTransaction.class));
    }
}
