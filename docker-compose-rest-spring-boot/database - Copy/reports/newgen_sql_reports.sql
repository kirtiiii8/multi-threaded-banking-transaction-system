-- NEWGEN BANKING TRANSACTION SYSTEM
-- REQUIRED SQL REPORTS
-- Database: MySQL 8 / InnoDB

USE banking_db;


-- REPORT 1: TOP 10 ACCOUNTS BY TRANSACTION VOLUME
-- Both source and destination transactions are counted.

SELECT
    a.account_number,
    COUNT(x.transaction_id) AS transaction_volume
FROM (
    SELECT transaction_id, source_account_id AS account_id
    FROM bank_transaction
    WHERE source_account_id IS NOT NULL

    UNION ALL

    SELECT transaction_id, destination_account_id AS account_id
    FROM bank_transaction
    WHERE destination_account_id IS NOT NULL
) x
JOIN account a ON a.account_id = x.account_id
GROUP BY a.account_id, a.account_number
ORDER BY transaction_volume DESC
LIMIT 10;


-- REPORT 2: FAILED TRANSACTIONS GROUPED BY REASON

SELECT
    error_category,
    reason,
    COUNT(*) AS failure_count
FROM failed_transaction
GROUP BY error_category, reason
ORDER BY failure_count DESC;


-- REPORT 3: DAILY TRANSACTION AMOUNT BY TYPE
-- Only successful transactions are included.

SELECT
    DATE(created_at) AS transaction_date,
    transaction_type,
    COUNT(*) AS total_transactions,
    SUM(amount) AS total_amount
FROM bank_transaction
WHERE status = 'SUCCESS'
GROUP BY DATE(created_at), transaction_type
ORDER BY transaction_date DESC, transaction_type;


-- REPORT 4: ACCOUNTS WITH MORE THAN N TRANSACTIONS

SET @min_transactions = 5;

SELECT
    a.account_number,
    a.balance,
    COUNT(x.transaction_id) AS transaction_count
FROM (
    SELECT transaction_id, source_account_id AS account_id
    FROM bank_transaction
    WHERE source_account_id IS NOT NULL

    UNION ALL

    SELECT transaction_id, destination_account_id AS account_id
    FROM bank_transaction
    WHERE destination_account_id IS NOT NULL
) x
JOIN account a ON a.account_id = x.account_id
GROUP BY a.account_id, a.account_number, a.balance
HAVING COUNT(x.transaction_id) > @min_transactions
ORDER BY transaction_count DESC;


-- REPORT 5: COMPLETE TRANSACTION HISTORY FOR A CUSTOMER
-- EXISTS prevents duplicate transactions when both accounts
-- involved in a transfer belong to the same customer.

SET @customer_id = 1;

SELECT
    c.customer_id,
    c.name AS customer_name,
    bt.transaction_id,
    bt.transaction_type,
    bt.amount,
    bt.status,
    src.account_number AS source_account,
    dest.account_number AS destination_account,
    bt.created_at
FROM customer c
JOIN bank_transaction bt
    ON EXISTS (
        SELECT 1
        FROM account a
        WHERE a.customer_id = c.customer_id
          AND (
              a.account_id = bt.source_account_id
              OR a.account_id = bt.destination_account_id
          )
    )
LEFT JOIN account src
    ON src.account_id = bt.source_account_id
LEFT JOIN account dest
    ON dest.account_id = bt.destination_account_id
WHERE c.customer_id = @customer_id
ORDER BY bt.created_at DESC;


-- EXPLAIN ANALYZE 1: ACCOUNT TRANSACTION VOLUME

EXPLAIN ANALYZE
SELECT
    a.account_number,
    COUNT(x.transaction_id) AS transaction_volume
FROM (
    SELECT transaction_id, source_account_id AS account_id
    FROM bank_transaction
    WHERE source_account_id IS NOT NULL

    UNION ALL

    SELECT transaction_id, destination_account_id AS account_id
    FROM bank_transaction
    WHERE destination_account_id IS NOT NULL
) x
JOIN account a ON a.account_id = x.account_id
GROUP BY a.account_id, a.account_number
ORDER BY transaction_volume DESC
LIMIT 10;


-- EXPLAIN ANALYZE 2: DAILY TRANSACTION TOTAL

EXPLAIN ANALYZE
SELECT
    DATE(created_at),
    transaction_type,
    SUM(amount)
FROM bank_transaction
WHERE status = 'SUCCESS'
GROUP BY DATE(created_at), transaction_type;


-- EXPLAIN ANALYZE 3: FAILED TRANSACTIONS BY ERROR CATEGORY

EXPLAIN ANALYZE
SELECT
    error_category,
    COUNT(*)
FROM failed_transaction
GROUP BY error_category;


-- INDEX DOCUMENTATION
-- Existing indexes:
-- account(customer_id)
-- bank_transaction(source_account_id)
-- bank_transaction(destination_account_id)
-- bank_transaction(status)
-- bank_transaction(created_at)
-- bank_transaction(transaction_id) UNIQUE
-- bank_transaction(idempotency_key) UNIQUE
-- failed_transaction(transaction_id) UNIQUE
--
-- Source/destination indexes support account transaction lookups.
-- Status index supports filtering successful transactions.
-- Created_at index supports date-based filtering and ordering.
-- Unique transaction_id and idempotency_key indexes enforce uniqueness.
