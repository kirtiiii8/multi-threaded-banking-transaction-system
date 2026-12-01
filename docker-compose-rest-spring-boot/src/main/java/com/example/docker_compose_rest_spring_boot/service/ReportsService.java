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
                COUNT(DISTINCT bt.id) AS transactionCount
            FROM account a
            JOIN customer c ON c.customer_id = a.customer_id
            LEFT JOIN bank_transaction bt
                ON (
                    bt.source_account_id = a.account_id
                    OR bt.destination_account_id = a.account_id
                )
                AND bt.status = 'SUCCESS'
            GROUP BY
                a.account_id, a.account_number,
                c.customer_id, c.name
            ORDER BY transactionCount DESC, a.account_id
            LIMIT 10
            """;

        return jdbcTemplate.queryForList(sql);
    }

    // 2. Failed transactions grouped by category and reason
    public List<Map<String, Object>> getFailuresByReason() {
        String sql = """
            SELECT
                error_category AS errorCategory,
                reason,
                COUNT(*) AS failureCount
            FROM failed_transaction
            GROUP BY error_category, reason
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
                COUNT(DISTINCT bt.id) AS transactionCount
            FROM account a
            JOIN customer c ON c.customer_id = a.customer_id
            JOIN bank_transaction bt
                ON (
                    bt.source_account_id = a.account_id
                    OR bt.destination_account_id = a.account_id
                )
                AND bt.status = 'SUCCESS'
            GROUP BY
                a.account_id, a.account_number, c.name
            HAVING COUNT(DISTINCT bt.id) > ?
            ORDER BY transactionCount DESC
            """;

        return jdbcTemplate.queryForList(sql, minimumTransactions);
    }

    // 5. Complete transaction history across all customer accounts
    public List<Map<String, Object>> getCustomerHistory(Long customerId) {
        String sql = """
            SELECT DISTINCT
                bt.transaction_id AS transactionId,
                bt.transaction_type AS transactionType,
                bt.amount AS amount,
                bt.status AS status,
                bt.idempotency_key AS idempotencyKey,
                bt.created_at AS createdAt,
                src.account_number AS sourceAccount,
                dest.account_number AS destinationAccount
            FROM bank_transaction bt
            LEFT JOIN account src
                ON src.account_id = bt.source_account_id
            LEFT JOIN account dest
                ON dest.account_id = bt.destination_account_id
            WHERE
                src.customer_id = ?
                OR dest.customer_id = ?
            ORDER BY bt.created_at DESC
            """;

        return jdbcTemplate.queryForList(sql, customerId, customerId);
    }
}
