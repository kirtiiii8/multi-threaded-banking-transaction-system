

\# Banking Transaction Processing System

\# Technical Design Note



\## 1. Technology Stack



\- Java 22

\- Spring Boot 4

\- Spring Data JPA / Hibernate

\- MySQL 8 with InnoDB

\- Maven

\- JUnit 5 and Mockito

\- SLF4J logging

\- ExecutorService for concurrent test execution



\## 2. Transaction Boundaries



Deposit, withdrawal and transfer operations are handled by service-layer methods annotated with @Transactional.



The database transaction ensures that related database changes are committed together or rolled back when an exception occurs.



\### Deposit

1\. Validate amount and idempotency key.

2\. Lock the destination account.

3\. Verify account status.

4\. Increase account balance.

5\. Save the transaction record.

6\. Commit the transaction.



\### Withdrawal

1\. Validate request and idempotency key.

2\. Lock the source account.

3\. Verify account status.

4\. Check sufficient balance.

5\. Decrease account balance.

6\. Save the transaction record.

7\. Commit the transaction.



\### Transfer

1\. Validate both account numbers.

2\. Reject transfers to the same account.

3\. Lock both accounts in sorted account-number order.

4\. Check account status and source balance.

5\. Debit the source account.

6\. Credit the destination account.

7\. Save the transaction record.

8\. Commit both balance changes together.



If an operation fails before commit, the transactional balance changes are rolled back.



\## 3. Concurrency Control and Locking



The application uses pessimistic write locking through Spring Data JPA.



AccountRepository provides locked account lookup methods using @Lock(LockModeType.PESSIMISTIC\_WRITE).



This prevents two concurrent transactions from modifying the same account balance without coordinating through the database lock.



For transfers, accounts are locked in sorted account-number order.



Consistent lock ordering reduces the possibility of deadlocks when two transfers involve the same accounts in opposite directions.



\## 4. Idempotency



Every transaction request must provide a unique idempotency key.



The application checks whether the key has already been used.



The bank\_transaction table also has a UNIQUE constraint on idempotency\_key.



This provides database-level protection against duplicate transaction records.



A repeated request must not apply the same balance change twice.



\## 5. Database Design and Index Selection



The system uses MySQL InnoDB.



Important constraints:



\- Primary keys uniquely identify records.

\- Foreign keys maintain customer-account and transaction-account relationships.

\- Unique account numbers prevent duplicate accounts.

\- Unique transaction IDs identify transactions.

\- Unique idempotency keys prevent duplicate transaction requests.

\- A non-negative account balance check protects account integrity in the DDL.



Important indexes:



| Index | Purpose |

|---|---|

| account(account\_number) UNIQUE | Fast account lookup |

| account(customer\_id) | Customer account lookup |

| bank\_transaction(source\_account\_id) | Source account history |

| bank\_transaction(destination\_account\_id) | Destination account history |

| bank\_transaction(status) | Filter by transaction status |

| bank\_transaction(created\_at) | Date-based transaction queries |

| bank\_transaction(transaction\_id) UNIQUE | Transaction identification |

| bank\_transaction(idempotency\_key) UNIQUE | Duplicate request protection |



\## 6. Exception Handling



The application uses custom exceptions for business failures:



\- AccountNotFoundException

\- InsufficientBalanceException

\- DuplicateTransactionException

\- InvalidTransactionException

\- ResourceNotFoundException



GlobalExceptionHandler converts application exceptions into appropriate HTTP error responses.



\## 7. Audit and Failure Tracking



The system maintains transaction audit information including:



\- Transaction ID

\- Operation

\- Result

\- Thread name

\- Event timestamp

\- Execution duration

\- Error category



Failed transaction records store the failure category, reason and timestamp.



These records support troubleshooting and transaction traceability.



\## 8. Performance and Concurrency Testing



JUnit 5 integration tests use ExecutorService to execute concurrent transaction requests.



The test suite covers:



\- Concurrent deposits

\- Concurrent withdrawals against a shared balance

\- Duplicate idempotency requests

\- Deposit, withdrawal and transfer business logic



A separate performance benchmark test measures transaction processing under different worker-thread configurations.



Actual benchmark timings and throughput are documented separately after execution.



\## 9. Data Integrity



The system uses:



\- Database transactions

\- Pessimistic account locking

\- Unique constraints

\- Foreign keys

\- Balance validation

\- Deterministic transfer lock ordering



These mechanisms help maintain consistent account balances during concurrent transaction processing.



\## 10. Limitations and Further Improvements



\- Structured logging with MDC correlation fields should be added and verified.

\- Failure and rejection audit persistence should be tested independently from the main transaction rollback.

\- Database DDL should be maintained as a versioned schema script instead of relying only on Hibernate schema updates.

\- Performance results should be recorded with actual measured values for 1, 5, 10 and 20 worker threads.



