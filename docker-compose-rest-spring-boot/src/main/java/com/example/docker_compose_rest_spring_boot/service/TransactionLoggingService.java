package com.example.docker_compose_rest_spring_boot.service;

import com.example.docker_compose_rest_spring_boot.exception.FailureDetails;
import com.example.docker_compose_rest_spring_boot.entity.BankTransaction;
import com.example.docker_compose_rest_spring_boot.entity.TransactionAudit;
import com.example.docker_compose_rest_spring_boot.entity.FailedTransaction;
import com.example.docker_compose_rest_spring_boot.repository.BankTransactionRepository;
import com.example.docker_compose_rest_spring_boot.repository.TransactionAuditRepository;
import com.example.docker_compose_rest_spring_boot.repository.FailedTransactionRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class TransactionLoggingService {

    private static final Logger log =
            LoggerFactory.getLogger(TransactionLoggingService.class);

    private final BankTransactionRepository bankTransactionRepository;
    private final TransactionAuditRepository auditRepository;
    private final FailedTransactionRepository failedRepository;

    public TransactionLoggingService(
            BankTransactionRepository bankTransactionRepository,
            TransactionAuditRepository auditRepository,
            FailedTransactionRepository failedRepository) {

        this.bankTransactionRepository = bankTransactionRepository;
        this.auditRepository = auditRepository;
        this.failedRepository = failedRepository;
    }

    @Transactional
    public void logSuccess(
            String transactionId,
            String operation,
            String sourceAccountNumber,
            String destinationAccountNumber,
            long duration) {

        String threadName = Thread.currentThread().getName();

        TransactionAudit audit = new TransactionAudit();
        audit.setTransactionId(transactionId);
        audit.setSourceAccountNumber(sourceAccountNumber);
        audit.setDestinationAccountNumber(destinationAccountNumber);
        audit.setThreadName(threadName);
        audit.setOperation(operation);
        audit.setResult("SUCCESS");
        audit.setDurationMs(duration);

        auditRepository.save(audit);

        try {
            MDC.put("transactionId", transactionId);
            MDC.put("operation", operation);
            MDC.put("sourceAccountNumber",
                    sourceAccountNumber == null ? "N/A" : sourceAccountNumber);
            MDC.put("destinationAccountNumber",
                    destinationAccountNumber == null ? "N/A" : destinationAccountNumber);
            MDC.put("threadName", threadName);
            MDC.put("result", "SUCCESS");
            MDC.put("durationMs", String.valueOf(duration));

            log.info("Bank transaction completed successfully");
        } finally {
            MDC.clear();
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logFailure(
            String operation,
            String requestKey,
            BigDecimal amount,
            String sourceAccountNumber,
            String destinationAccountNumber,
            long duration,
            RuntimeException exception) {

        String threadName = Thread.currentThread().getName();
        String errorCategory = FailureDetails.category(exception);
        String customerReason = FailureDetails.customerMessage(errorCategory);

        log.warn("Transaction failure. Operation: {}, Category: {}, Details: {}",
                operation, errorCategory, exception.getMessage(), exception);

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            try {
                MDC.put("transactionId", requestKey);
                MDC.put("operation", operation);
                MDC.put("sourceAccountNumber",
                        sourceAccountNumber == null ? "N/A" : sourceAccountNumber);
                MDC.put("destinationAccountNumber",
                        destinationAccountNumber == null ? "N/A" : destinationAccountNumber);
                MDC.put("threadName", threadName);
                MDC.put("result", "REJECTED");
                MDC.put("durationMs", String.valueOf(duration));
                MDC.put("errorCategory", errorCategory);

                log.warn("Bank transaction rejected: {}", customerReason);
            } finally {
                MDC.clear();
            }
            return;
        }

        String failureKey = "FAILURE-" + UUID.randomUUID();

        BankTransaction failedTransaction = new BankTransaction();
        failedTransaction.setTransactionType(operation);
        failedTransaction.setAmount(amount);
        failedTransaction.setStatus("FAILED");
        failedTransaction.setIdempotencyKey(failureKey);

        BankTransaction savedTransaction =
                bankTransactionRepository.saveAndFlush(failedTransaction);

        String failureTransactionId = savedTransaction.getTransactionId();

        TransactionAudit audit = new TransactionAudit();
        audit.setTransactionId(failureTransactionId);
        audit.setSourceAccountNumber(sourceAccountNumber);
        audit.setDestinationAccountNumber(destinationAccountNumber);
        audit.setThreadName(threadName);
        audit.setOperation(operation);
        audit.setResult("FAILED");
        audit.setDurationMs(duration);
        audit.setErrorCategory(errorCategory);

        auditRepository.save(audit);

        FailedTransaction failed = new FailedTransaction();
        failed.setTransactionId(failureTransactionId);
        failed.setRequestKey(requestKey);
        failed.setErrorCategory(errorCategory);
        failed.setReason(customerReason);

        failedRepository.save(failed);

        try {
            MDC.put("transactionId", failureTransactionId);
            MDC.put("operation", operation);
            MDC.put("sourceAccountNumber",
                    sourceAccountNumber == null ? "N/A" : sourceAccountNumber);
            MDC.put("destinationAccountNumber",
                    destinationAccountNumber == null ? "N/A" : destinationAccountNumber);
            MDC.put("threadName", threadName);
            MDC.put("result", "FAILED");
            MDC.put("durationMs", String.valueOf(duration));
            MDC.put("errorCategory", errorCategory);

            log.warn("Bank transaction failed: {}", customerReason);
        } finally {
            MDC.clear();
        }
    }
}