

\# Banking Transaction Processing System



\## 1. System Architecture



```mermaid

flowchart TB

&#x20;   U\[Client / Postman]

&#x20;   C\[REST Controllers]

&#x20;   V\[Request Validation]

&#x20;   S\[Transaction Service]

&#x20;   L\[Account Locking]

&#x20;   R\[Spring Data JPA Repositories]

&#x20;   DB\[(MySQL 8 - banking\_db)]

&#x20;   A\[Transaction Audit Service]

&#x20;   E\[Global Exception Handler]

&#x20;   T\[Bounded Task Executor]



&#x20;   U --> C

&#x20;   C --> V

&#x20;   V --> S

&#x20;   S --> L

&#x20;   L --> R

&#x20;   R --> DB

&#x20;   S --> A

&#x20;   A --> DB

&#x20;   C --> E

&#x20;   T -. Concurrent execution .-> S

```



\## 2. Entity Relationship Diagram



```mermaid

erDiagram

&#x20;   CUSTOMER ||--o{ ACCOUNT : owns

&#x20;   ACCOUNT ||--o{ BANK\_TRANSACTION : source

&#x20;   ACCOUNT ||--o{ BANK\_TRANSACTION : destination

&#x20;   BANK\_TRANSACTION ||--o{ TRANSACTION\_AUDIT : generates

&#x20;   BANK\_TRANSACTION ||--o| FAILED\_TRANSACTION : may\_have



&#x20;   CUSTOMER {

&#x20;       BIGINT customer\_id PK

&#x20;       VARCHAR name

&#x20;       VARCHAR email UK

&#x20;       VARCHAR phone UK

&#x20;   }



&#x20;   ACCOUNT {

&#x20;       BIGINT account\_id PK

&#x20;       BIGINT customer\_id FK

&#x20;       VARCHAR account\_number UK

&#x20;       DECIMAL balance

&#x20;       VARCHAR status

&#x20;   }



&#x20;   BANK\_TRANSACTION {

&#x20;       BIGINT id PK

&#x20;       VARCHAR transaction\_id UK

&#x20;       VARCHAR transaction\_type

&#x20;       DECIMAL amount

&#x20;       BIGINT source\_account\_id FK

&#x20;       BIGINT destination\_account\_id FK

&#x20;       VARCHAR status

&#x20;       VARCHAR idempotency\_key UK

&#x20;       TIMESTAMP created\_at

&#x20;   }



&#x20;   TRANSACTION\_AUDIT {

&#x20;       BIGINT audit\_id PK

&#x20;       VARCHAR transaction\_id FK

&#x20;       TIMESTAMP event\_timestamp

&#x20;       VARCHAR thread\_name

&#x20;       VARCHAR operation

&#x20;       VARCHAR result

&#x20;       BIGINT duration\_ms

&#x20;       VARCHAR error\_category

&#x20;   }



&#x20;   FAILED\_TRANSACTION {

&#x20;       BIGINT failure\_id PK

&#x20;       VARCHAR transaction\_id FK

&#x20;       VARCHAR error\_category

&#x20;       VARCHAR reason

&#x20;       TIMESTAMP failed\_at

&#x20;   }

```



\## 3. Transaction Processing Flow



```mermaid

flowchart TD

&#x20;   A\[Receive transaction request] --> B\[Validate request]

&#x20;   B --> C{Valid request?}

&#x20;   C -- No --> D\[Reject request]

&#x20;   C -- Yes --> E\[Check idempotency key]

&#x20;   E --> F{Duplicate?}

&#x20;   F -- Yes --> G\[Reject duplicate]

&#x20;   F -- No --> H\[Acquire account lock]

&#x20;   H --> I\[Check account status and balance]

&#x20;   I --> J{Business rules passed?}

&#x20;   J -- No --> K\[Reject transaction]

&#x20;   J -- Yes --> L\[Update account balance]

&#x20;   L --> M\[Save transaction]

&#x20;   M --> N\[Commit database transaction]

&#x20;   N --> O\[Record successful audit]

```



\## 4. Important Design Decisions



\- MySQL InnoDB provides transactional database operations.

\- Pessimistic write locking protects account balance updates.

\- Transfers acquire account locks in sorted account-number order to reduce deadlocks.

\- Unique idempotency keys prevent duplicate transaction processing.

\- Database transactions maintain atomicity of balance updates and transaction records.

\- Concurrent tests use Java ExecutorService.



