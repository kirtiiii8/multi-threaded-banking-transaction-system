package com.example.docker_compose_rest_spring_boot.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ReportsService {

    private final JdbcTemplate jdbcTemplate;

    public ReportsService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // 1. Top 10 accounts by successful transaction volume
    
public List<Map<String, Object>> getTopAccounts() {
    String sql = """
        SELECT
            a.account_id AS accountId,
            a.account_number AS accountNumber,
            c.customer_id AS customerId,
            c.name AS customerName,

            (
                SELECT COUNT(*)
                FROM bank_transaction bt
                    FORCE INDEX (idx_transaction_source_status)
                WHERE bt.source_account_id = a.account_id
                  AND bt.status = 'SUCCESS'
            )
            +
            (
                SELECT COUNT(*)
                FROM bank_transaction bt
                    FORCE INDEX (idx_transaction_destination_status)
                WHERE bt.destination_account_id = a.account_id
                  AND bt.status = 'SUCCESS'
            )
            -
            (
                SELECT COUNT(*)
                FROM bank_transaction bt
                    FORCE INDEX (idx_transaction_source_status)
                WHERE bt.source_account_id = a.account_id
                  AND bt.destination_account_id = a.account_id
                  AND bt.status = 'SUCCESS'
            ) AS transactionCount

        FROM account a
        JOIN customer c
            ON c.customer_id = a.customer_id

        ORDER BY transactionCount DESC, a.account_id
        LIMIT 10
        """;

    return jdbcTemplate.queryForList(sql);
}


    // 2. Failed transactions grouped by normalized category and reason
    public List<Map<String, Object>> getFailuresByReason() {
        String sql = """
            SELECT
                CASE
                    WHEN LOWER(error_category) IN (
                        'insufficientbalanceexception',
                        'insufficient_balance'
                    )
                    THEN 'INSUFFICIENT_BALANCE'
                    ELSE error_category
                END AS errorCategory,

                CASE
                    WHEN LOWER(error_category) IN (
                        'insufficientbalanceexception',
                        'insufficient_balance'
                    )
                    THEN 'Insufficient balance. Please check your available balance.'
                    ELSE reason
                END AS reason,

                COUNT(*) AS failureCount
            FROM failed_transaction
            GROUP BY
                CASE
                    WHEN LOWER(error_category) IN (
                        'insufficientbalanceexception',
                        'insufficient_balance'
                    )
                    THEN 'INSUFFICIENT_BALANCE'
                    ELSE error_category
                END,
                CASE
                    WHEN LOWER(error_category) IN (
                        'insufficientbalanceexception',
                        'insufficient_balance'
                    )
                    THEN 'Insufficient balance. Please check your available balance.'
                    ELSE reason
                END
            ORDER BY failureCount DESC
            """;

        return jdbcTemplate.queryForList(sql);
    }

    // 3. Daily successful transaction amount grouped by type
    public List<Map<String, Object>> getDailyAmounts() {
        String sql = """
            SELECT
                DATE(created_at) AS transactionDate,
                transaction_type AS transactionType,
                COUNT(*) AS transactionCount,
                SUM(amount) AS totalAmount
            FROM bank_transaction
            WHERE status = 'SUCCESS'
            GROUP BY DATE(created_at), transaction_type
            ORDER BY transactionDate DESC, transactionType
            """;

        return jdbcTemplate.queryForList(sql);
    }

    // 4. Accounts having more than N successful transactions
    public List<Map<String, Object>> getAccountsOverTransactionLimit(
        long minimumTransactions) {

    String sql = """
        SELECT
            a.account_id AS accountId,
            a.account_number AS accountNumber,
            c.name AS customerName,
            tx.transactionCount AS transactionCount
        FROM account a
        JOIN customer c
            ON c.customer_id = a.customer_id
        JOIN (
            SELECT
                activity.accountId,
                COUNT(*) AS transactionCount
            FROM (
                SELECT
                    source_account_id AS accountId,
                    id AS transactionId
                FROM bank_transaction
                WHERE status = 'SUCCESS'
                    AND source_account_id IS NOT NULL

                UNION

                SELECT
                    destination_account_id AS accountId,
                    id AS transactionId
                FROM bank_transaction
                WHERE status = 'SUCCESS'
                    AND destination_account_id IS NOT NULL
            ) activity
            GROUP BY activity.accountId
            HAVING COUNT(*) > ?
        ) tx
            ON tx.accountId = a.account_id
        ORDER BY transactionCount DESC
        """;

    return jdbcTemplate.queryForList(sql, minimumTransactions);
}
    // 5. Complete transaction history across all customer accounts
    public List<Map<String, Object>> getCustomerHistory(Long customerId) {
    String sql = """
        SELECT
            bt.transaction_id AS transactionId,
            bt.transaction_type AS transactionType,
            bt.amount AS amount,
            bt.status AS status,
            bt.idempotency_key AS idempotencyKey,
            bt.created_at AS createdAt,
            src.account_number AS sourceAccount,
            dest.account_number AS destinationAccount
        FROM account customer_account
        JOIN bank_transaction bt
            ON bt.source_account_id = customer_account.account_id
        LEFT JOIN account src
            ON src.account_id = bt.source_account_id
        LEFT JOIN account dest
            ON dest.account_id = bt.destination_account_id
        WHERE customer_account.customer_id = ?

        UNION DISTINCT

        SELECT
            bt.transaction_id AS transactionId,
            bt.transaction_type AS transactionType,
            bt.amount AS amount,
            bt.status AS status,
            bt.idempotency_key AS idempotencyKey,
            bt.created_at AS createdAt,
            src.account_number AS sourceAccount,
            dest.account_number AS destinationAccount
        FROM account customer_account
        JOIN bank_transaction bt
            ON bt.destination_account_id = customer_account.account_id
        LEFT JOIN account src
            ON src.account_id = bt.source_account_id
        LEFT JOIN account dest
            ON dest.account_id = bt.destination_account_id
        WHERE customer_account.customer_id = ?

        ORDER BY createdAt DESC
        """;

    return jdbcTemplate.queryForList(sql, customerId, customerId);
}
}

