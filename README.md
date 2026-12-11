# Multi-Threaded Banking Transaction Processing System

A full-stack banking application developed using **Java 22, Spring Boot 4.0.1, React 19 and MySQL 8**. The application provides separate Admin and Customer Panels for managing customers, bank accounts and banking transactions.

Administrators can create customers, manage bank accounts, monitor transactions, view failed transactions and generate reports. Customers can activate their accounts, log in, view their linked bank accounts and perform banking operations such as deposits, withdrawals and fund transfers.

The system focuses on secure and reliable transaction processing using database transactions, pessimistic locking, duplicate transaction prevention, audit logging, concurrency handling and performance testing.

---

## Tech Stack

| Component | Technology |
|---|---|
| Programming Language | Java 22 |
| Backend Framework | Spring Boot 4.0.1 |
| Frontend | React 19 |
| Database | MySQL 8 |
| ORM | Spring Data JPA / Hibernate |
| Build Tool | Maven |
| Frontend Build Tool | Vite 8 |
| Runtime Environment | Node.js 24 |
| Package Manager | npm 11 |
| API Testing | Postman |
| IDE | Visual Studio Code |
| Security | Spring Security, JWT and BCrypt |
| Testing Framework | JUnit 5 and Spring Boot Test |

---

## Features Implemented

### 1. Admin Panel

- **Admin Dashboard:** Provides an overview of customers, accounts and banking transactions.
- **Customer Creation:** Admin can create new customers by entering their details.
- **Automatic Account Generation:** A bank account is generated when a new customer is created.
- **Account Number Generation:** Unique account numbers are generated automatically.
- **Activation Code Generation:** A unique activation code is generated for new customers.
- **Additional Account Creation:** Admin can create additional accounts for existing customers.
- **Customer Management:** View customer information and associated bank accounts.
- **Account Management:** View account numbers, balances and account statuses.
- **Transaction Management:** View banking transaction records.
- **Failed Transactions:** Monitor unsuccessful transactions and their failure reasons.
- **Reports and Analytics:** Generate reports to analyze transaction activity and customer account information.

### 2. Customer Authentication

- **First-Time Account Activation:** Customers activate their accounts using their account number and activation code.
- **Activation Code Expiry:** Activation codes are valid for 24 hours.
- **Secure Authentication:** Uses JWT-based authentication.
- **Password Security:** Passwords are protected using BCrypt hashing.
- **Customer Access Control:** Customers can access their own account-related information.
- **Role-Based Access:** Separate access permissions are maintained for Admin and Customer roles.

### 3. Customer Panel

- **Account Overview:** View linked bank accounts, account numbers, available balances and account status.
- **Deposit:** Add money to an active bank account.
- **Withdrawal:** Withdraw money after validating account status and available balance.
- **Fund Transfer:** Transfer money from one bank account to another.
- **Transaction History:** View transaction records and their details.
- **Account Validation:** Account status and validity are checked before processing transactions.

### 4. Reports and Analytics

The Admin Panel provides five reports:

1. **Top 10 Accounts by Transaction Volume:** Displays the top 10 accounts ranked by successful transaction count.
2. **Failed Transactions Grouped by Reason:** Displays failed transaction counts grouped by error category and reason.
3. **Daily Transaction Summary:** Displays daily successful transaction counts and total amounts grouped by transaction type.
4. **High Activity Accounts:** Identifies accounts having more than a specified number of successful transactions.
5. **Customer Transaction History:** Retrieves transaction history associated with a customer's linked accounts.

### 5. Transaction Reliability and Concurrency Handling

- **Duplicate Transaction Prevention:** Uses idempotency keys to prevent duplicate transaction processing.
- **Duplicate Request Handling:** Repeated requests with the same idempotency key and same details return the original transaction result.
- **Pessimistic Database Locking:** Uses database-level locking to prevent conflicting simultaneous account balance updates.
- **Transactional Management:** Uses Spring's `@Transactional` annotation to maintain data consistency.
- **Transfer Lock Ordering:** Locks source and destination accounts in a consistent order to reduce deadlock risk.
- **Balance Validation:** Prevents withdrawals and transfers that exceed the available account balance.
- **Account Validation:** Checks account existence and status before processing transactions.
- **Failed Transaction Tracking:** Records unsuccessful transaction attempts and their failure details.
- **Audit Logging:** Maintains transaction audit information, including timestamps, thread names, operation, result and execution duration.
- **Exception Handling:** Uses custom exceptions and centralized exception handling for transaction errors.

### 6. Automated Testing

The project uses JUnit 5 and Spring Boot Test for automated testing.

The test suite includes:

- **Deposit Tests:** Verify successful deposit operations and validation.
- **Withdrawal Tests:** Verify withdrawal processing and insufficient balance handling.
- **Transfer Tests:** Verify fund transfer operations.
- **Concurrency Tests:** Validate account balance consistency during simultaneous transactions.
- **Idempotency Tests:** Verify duplicate request handling and prevention of duplicate transaction records.
- **Rollback Tests:** Verify transaction rollback when processing or logging fails.
- **Validation Tests:** Test invalid transaction amounts and account validation.
- **Logging Tests:** Verify transaction audit and logging behaviour.
- **Exception Handling Tests:** Verify appropriate error responses.

### 7. Performance Testing

The project includes a dedicated performance benchmark to evaluate the processing of **50,000 banking transactions** using different worker thread configurations.

**Transaction Workload:**

| Transaction Type | Number of Transactions |
|---|---:|
| Deposits | 20,000 |
| Withdrawals | 20,000 |
| Fund Transfers | 10,000 |
| **Total** | **50,000** |

**Performance Test Configuration:**

- Total Transactions: 50,000
- Worker Threads: 1, 5, 10 and 20
- Test Accounts: 20
- Transaction Amount: ₹10
- Initial Account Balance: ₹10,000
- Separate benchmark runs for each worker thread configuration.

**Performance Metrics:**

- Total number of attempted transactions.
- Number of successful transactions.
- Number of failed transactions.
- Total execution time.
- Transaction throughput.
- Execution performance across different worker thread configurations.

Benchmark results are exported into CSV files for analysis.

---

## Project Architecture

The backend follows a layered architecture:

1. **Configuration Layer:** Contains application, security, CORS and asynchronous execution configurations.
2. **Controller Layer:** Handles incoming REST API requests.
3. **Service Layer:** Contains business logic, authentication, reporting and transaction processing.
4. **Repository Layer:** Communicates with the MySQL database through Spring Data JPA.
5. **Entity Layer:** Represents database tables and their relationships.
6. **DTO Layer:** Transfers data between API requests and responses.
7. **Exception Layer:** Handles application-specific exceptions and error responses.

The frontend is developed using React and communicates with the backend through REST APIs.

---

## Reports API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/reports/top-accounts` | Retrieve top 10 accounts |
| GET | `/api/reports/failed-by-reason` | Retrieve failed transactions grouped by reason |
| GET | `/api/reports/daily-amounts` | Retrieve daily transaction summaries |
| GET | `/api/reports/accounts-over?transactions=N` | Retrieve accounts exceeding a transaction threshold |
| GET | `/api/reports/customer/{customerId}/history` | Retrieve customer transaction history |

---

## Database Design

The application uses MySQL 8 as its relational database.

The database is named `banking_db` and stores customer information, account details, transaction records, failed transaction information and audit logs.

### Database Tables

| Table Name | Description |
|---|---|
| `customer` | Stores customer information and authentication-related details. |
| `account` | Stores account numbers, balances, customer relationships and account statuses. |
| `bank_transaction` | Stores deposit, withdrawal and fund transfer records. |
| `failed_transaction` | Stores unsuccessful transaction attempts and their failure details. |
| `transaction_audit` | Stores transaction audit information, timestamps, thread names and execution duration. |

### Database Integrity

- Account balances are protected against negative values.
- Account and customer relationships are maintained through foreign keys.
- Transaction identifiers and idempotency keys have uniqueness constraints.
- Indexes are maintained to improve transaction and report query performance.
- Transaction operations use database locking and transactional management to maintain consistency.

---

## Project Structure

```text
banking-system/
│
├── docker-compose-rest-spring-boot/       # Spring Boot Backend
│   │
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/example/docker_compose_rest_spring_boot/
│   │   │   │   │
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── entity/
│   │   │   │   ├── exception/
│   │   │   │   ├── repository/
│   │   │   │   ├── security/
│   │   │   │   └── service/
│   │   │   │
│   │   └── resources/
│   │       ├── application.properties
│   │       └── application.example.properties
│   │
│   ├── src/test/
│   │   └── java/
│   │       └── com/example/docker_compose_rest_spring_boot/
│   │           ├── GlobalExceptionHandlerTests.java
│   │           ├── TransactionConcurrencyIntegrationTests.java
│   │           ├── TransactionLoggingServiceTests.java
│   │           ├── TransactionPerformanceBenchmarkTests.java
│   │           ├── TransactionRollbackIntegrationTests.java
│   │           ├── TransactionServiceTests.java
│   │           └── TransactionValidationTests.java
│   │
│   └── pom.xml
│
├── banking-frontend/                      # React Frontend
│   │
│   ├── src/
│   │   ├── AdminPanel.jsx
│   │   ├── CustomerPanel.jsx
│   │   ├── TransactionPanel.jsx
│   │   ├── api.js
│   │   ├── App.jsx
│   │   └── ...
│   │
│   ├── package.json
│   └── ...
│
├── database/
│   └── create_database.sql
│
└── README.md
```

---

## Database Setup and Configuration

### 1. Install MySQL

Install MySQL 8 and make sure the MySQL server is running.

### 2. Create the Database

Open MySQL Workbench and execute:

```sql
CREATE DATABASE banking_db;
```

If the database already exists, skip this step.

### 3. Configure the Backend Connection

In the backend project's `src/main/resources/` directory, use the `application.example.properties` file as a reference to configure your local `application.properties`.

Update the database URL, username and password according to your MySQL installation.

The local `application.properties` file should not be committed to Git.

### 4. Database Schema

The project contains a database setup script:

```text
database/create_database.sql
```

Execute the SQL script in MySQL Workbench when setting up the database schema.

---

## Running the Application

### Backend

1. Open the backend folder:

```powershell
cd docker-compose-rest-spring-boot
```

2. Make sure MySQL is running and the database connection is configured.
3. Start the Spring Boot application:

```powershell
mvn spring-boot:run
```

Backend URL:

`http://localhost:8080`

### Frontend

1. Open a new terminal inside the frontend directory:

```powershell
cd banking-frontend
```

2. Install dependencies:

```powershell
npm install
```

3. Start the React development server:

```powershell
npm run dev
```

Frontend URL:

`http://localhost:5173`

---

## Testing

Run the backend test suite using:

```powershell
mvn test
```

To compile the backend without running tests:

```powershell
mvn -DskipTests compile
```

The project also includes a dedicated performance benchmark for evaluating transaction processing with multiple worker threads.
