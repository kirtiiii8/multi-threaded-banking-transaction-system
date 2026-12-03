\# Multi-Threaded Banking Transaction Processing System



A full-stack banking application designed to manage customers, bank accounts, and financial transactions while maintaining data consistency, transaction security, and reliability under concurrent operations.



The system provides separate Admin and Customer portals. It supports customer activation, authentication, account management, deposits, withdrawals, fund transfers, transaction history, audit logging, and reporting.



\---



\## 1. Project Overview



The \*\*Multi-Threaded Banking Transaction Processing System\*\* is a Java-based banking application developed using Spring Boot, React, and MySQL.



The main objective of this project is to build a reliable banking system that can process multiple financial transactions while protecting account balances and maintaining database integrity.



The application focuses on:



\- Secure customer and admin authentication.

\- Customer and bank account management.

\- Deposit, withdrawal, and fund transfer operations.

\- Concurrent transaction processing.

\- Database locking and transaction management.

\- Idempotency to prevent duplicate transactions.

\- Transaction audit logging and failure tracking.

\- Reports and transaction history.



\### Project Status



\*\*Work in Progress\*\*



Core banking operations, authentication, transaction reliability, audit logging, and multiple backend test cases have been implemented. Performance benchmarking and further testing are ongoing.



\---



\## 2. Technology Stack



| Category | Technology |

|---|---|

| Backend Language | Java 22 |

| Backend Framework | Spring Boot 4.0.1 |

| Build Tool | Maven |

| Frontend | React 19 |

| Frontend Build Tool | Vite 8 |

| Database | MySQL 8 |

| ORM | Spring Data JPA / Hibernate |

| Security | Spring Security |

| Authentication | JWT |

| Password Hashing | BCrypt |

| API Communication | Axios |

| Testing | JUnit 5, Spring Boot Test |

| IDE | Visual Studio Code |

| Runtime | Node.js 24, npm 11 |



\---



\## 3. Main Features



\### 3.1 Admin Portal



The Admin Portal provides administrative control over customers, accounts, and banking activities.



Features include:



\- Admin authentication.

\- Create new customers.

\- Generate customer activation codes.

\- Create the customer's first bank account.

\- Create additional accounts.

\- View and manage customer and account information.

\- Monitor successful transactions.

\- View failed transactions.

\- Access banking reports.



\### 3.2 Customer Activation and Authentication



New customers must activate their accounts before accessing the customer portal.



Activation flow:



1\. Admin creates a customer and their first bank account.

2\. The system generates an activation code.

3\. The activation code is valid for 24 hours.

4\. The customer enters their account number and activation code.

5\. After successful verification, the customer sets a password.

6\. The customer can then log in using their account number and password.



The backend also supports PIN setup and PIN-based authentication.



Security features:



\- Password hashing using BCrypt.

\- PIN hashing using BCrypt.

\- JWT-based authentication.

\- Protected backend APIs.

\- One-time customer activation.



\### 3.3 Customer Portal



Customers can access their banking operations through the Customer Portal.



Features include:



\- Customer login.

\- View account details.

\- Check account balances.

\- Deposit money.

\- Withdraw money.

\- Transfer money between accounts.

\- View transaction history.



\### 3.4 Deposit Operations



Customers can deposit money into an active bank account.



The backend validates the transaction amount and account status before updating the balance.



\### 3.5 Withdrawal Operations



Customers can withdraw money from their accounts.



The system checks:



\- Whether the account exists.

\- Whether the account is active.

\- Whether the withdrawal amount is valid.

\- Whether sufficient balance is available.



Invalid transactions are rejected without incorrectly changing the account balance.



\### 3.6 Fund Transfer



Customers can transfer money between bank accounts.



The backend validates both accounts and the transfer amount before processing the transaction.



Account locking is used to protect balances during concurrent transfers.



\### 3.7 Idempotency



Idempotency prevents duplicate financial transactions when the same request is submitted more than once.



The system uses an idempotency key for deposit, withdrawal, and transfer requests.



\- Repeating the same request with the same key returns the original transaction result.

\- Reusing the same key with different request details is rejected.

\- A unique database constraint protects transaction keys.



This helps prevent accidental duplicate deposits, withdrawals, and transfers.



\### 3.8 Concurrent Transaction Processing



The application uses Java concurrency features and database-level locking to handle simultaneous transactions.



Implemented reliability mechanisms include:



\- Asynchronous transaction execution configuration.

\- Configurable thread pool.

\- Pessimistic database locking.

\- Consistent account locking order during transfers.

\- Transaction management using `@Transactional`.



For transfers, accounts are locked in a consistent account-number order to reduce the possibility of deadlocks when opposite-direction transfers happen simultaneously.



\### 3.9 Transaction Logging and Audit



The system maintains transaction logs and audit records to track banking activities.



Audit information includes:



\- Transaction ID.

\- Source account number.

\- Destination account number.

\- Operation type.

\- Thread name.

\- Transaction result.

\- Execution duration.

\- Error category.

\- Event timestamp.



The system also maintains failed transaction records for monitoring and debugging.



\### 3.10 Reports and Analytics



The Admin Portal provides reports for monitoring banking activities.



Implemented report categories include:



1\. Top accounts.

2\. Failed transactions grouped by reason.

3\. Daily successful transaction amounts.

4\. Accounts with transaction activity above a specified threshold.

5\. Customer transaction history.



\---



\## 4. System Architecture



The application follows a layered architecture.



\### Frontend Layer



The React frontend provides separate interfaces for administrators and customers.



It communicates with the backend through REST APIs using Axios.



\### Backend Layer



The Spring Boot backend handles:



\- Authentication and authorization.

\- Request validation.

\- Customer and account management.

\- Banking transaction processing.

\- Transaction concurrency and locking.

\- Audit logging.

\- Reports.



\### Database Layer



MySQL stores customer information, account details, transactions, audit records, and failed transaction information.



Spring Data JPA and Hibernate are used for database operations.



\### Request Flow



```text

&#x20;         React Frontend

&#x20;                |

&#x20;                |

&#x20;            Axios API

&#x20;                |

&#x20;                v

&#x20;      Spring Boot Controllers

&#x20;                |

&#x20;                v

&#x20;         Service Layer

&#x20;                |

&#x20;      ---------------------

&#x20;      |         |         |

&#x20;      v         v         v

&#x20;  Validation  Security  Business

&#x20;                        Logic

&#x20;      |         |         |

&#x20;      ---------------------

&#x20;                |

&#x20;                v

&#x20;         Repository Layer

&#x20;                |

&#x20;                v

&#x20;             MySQL

```



\---



\## 5. Project Structure



The project contains two main applications: Backend and Frontend.



```text

banking-system/

|

|-- docker-compose-rest-spring-boot/

|   |

|   |-- src/

|   |   |-- main/

|   |   |   |-- java/

|   |   |   |   |-- com/example/docker\_compose\_rest\_spring\_boot/

|   |   |   |       |

|   |   |   |       |-- config/

|   |   |   |       |-- controller/

|   |   |   |       |-- dto/

|   |   |   |       |-- entity/

|   |   |   |       |-- exception/

|   |   |   |       |-- repository/

|   |   |   |       |-- security/

|   |   |   |       |-- service/

|   |   |   |

|   |   |   |-- resources/

|   |   |

|   |   |-- test/

|   |       |-- java/

|   |

|   |-- pom.xml

|   |-- application.example.properties

|

|-- banking-frontend/

|   |

|   |-- src/

|   |   |-- assets/

|   |   |-- AdminPanel.jsx

|   |   |-- CustomerPanel.jsx

|   |   |-- TransactionPanel.jsx

|   |   |-- App.jsx

|   |   |-- App.css

|   |   |-- api.js

|   |   |-- index.css

|   |   |-- main.jsx

|   |

|   |-- public/

|   |-- index.html

|   |-- package.json

|   |-- vite.config.js

|

|-- README.md

```



\### Backend Package Description



| Package | Responsibility |

|---|---|

| `config` | Application configuration, CORS, asynchronous execution, and security configuration |

| `controller` | REST API endpoints |

| `dto` | Request and response data transfer objects |

| `entity` | Database entities |

| `exception` | Custom exceptions and global exception handling |

| `repository` | Database access using Spring Data JPA |

| `security` | JWT authentication and security-related classes |

| `service` | Business logic and transaction processing |



\### Frontend File Description



| File | Responsibility |

|---|---|

| `AdminPanel.jsx` | Admin portal |

| `CustomerPanel.jsx` | Customer portal |

| `TransactionPanel.jsx` | Banking transaction interface |

| `App.jsx` | Main React application |

| `api.js` | Backend API communication |

| `App.css` | Application styling |

| `index.css` | Global styling |

| `main.jsx` | React application entry point |



\---



\## 6. Database Configuration



The project uses \*\*MySQL 8\*\* as its relational database.



\### Database Name



```sql

CREATE DATABASE banking\_db;

```



Select the database:



```sql

USE banking\_db;

```



The application uses Spring Data JPA and Hibernate to manage database operations.



The database contains entities for:



\- Customers.

\- Bank accounts.

\- Banking transactions.

\- Customer OTP records.

\- Failed transactions.

\- Transaction audit records.



The application configuration uses Hibernate's update mode to synchronize entity changes with the database schema.



\*\*Important:\*\* Do not delete or reset the existing database when running the project if it contains banking data.



\### Backend Configuration



The backend uses local application configuration for database and security settings.



The project keeps an example configuration file named:



`application.example.properties`



Create your own local `application.properties` using the example file and configure the required database and security values.



Never commit actual database passwords, admin credentials, or JWT secrets to GitHub.



\---



\## 7. How to Run the Project Using Visual Studio Code



\### Prerequisites



Install the following:



\- Java JDK 22.

\- Apache Maven 3.9.11.

\- MySQL 8.

\- Node.js 24.

\- npm.

\- Visual Studio Code.



Verify installations:



```powershell

java -version

mvn -version

node -v

npm -v

```



\### Step 1: Open the Project



Open Visual Studio Code.



Select:



`File → Open Folder`



Choose the main project folder:



```text

C:\\Users\\Hp\\OneDrive\\Desktop\\banking-system

```



\### Step 2: Configure MySQL



Start MySQL Server.



Create the database:



```sql

CREATE DATABASE banking\_db;

```



Make sure your backend database configuration contains the correct MySQL connection URL, username, and password.



\### Step 3: Start the Backend



Open the VS Code terminal.



Navigate to the backend folder:



```powershell

cd "C:\\Users\\Hp\\OneDrive\\Desktop\\banking-system\\docker-compose-rest-spring-boot"

```



Run the Spring Boot application:



```powershell

mvn spring-boot:run

```



The backend runs at:



```text

http://localhost:8080

```



\### Step 4: Start the Frontend



Open a second terminal in VS Code.



Navigate to the frontend folder:



```powershell

cd "C:\\Users\\Hp\\OneDrive\\Desktop\\banking-system\\banking-frontend"

```



Install dependencies if this is the first run:



```powershell

npm install

```



Start the React development server:



```powershell

npm run dev

```



The frontend runs at:



```text

http://localhost:5173

```



\### Step 5: Open the Application



Open your browser and visit:



```text

http://localhost:5173

```



The application interface will be displayed.



Keep both backend and frontend terminals running while using the application.



\---



\## 8. Application Workflow



\### Admin Workflow



1\. Start the application.

2\. Log in through the Admin Portal.

3\. Create a new customer.

4\. Create the customer's first bank account.

5\. Generate the activation code.

6\. Use the customer activation details to activate the account.

7\. Manage customers and accounts.

8\. Monitor transactions and reports.



\### Customer Workflow



1\. Open the Customer Portal.

2\. Enter the account number and activation code for first-time activation.

3\. Set the account password.

4\. Log in using the account number and password.

5\. View account details and balance.

6\. Deposit, withdraw, or transfer money.

7\. Check transaction history.



\---



\## 9. Testing



The backend uses JUnit 5 and Spring Boot Test.



The test classes cover different areas of the banking application.



| Test Class | Testing Area |

|---|---|

| `DockerComposeRestSpringBootApplicationTests` | Application context |

| `GlobalExceptionHandlerTests` | Global exception handling |

| `TransactionConcurrencyIntegrationTests` | Concurrent transaction behavior |

| `TransactionLoggingServiceTests` | Transaction logging |

| `TransactionPerformanceBenchmarkTests` | Performance benchmark test class |

| `TransactionRollbackIntegrationTests` | Transaction rollback |

| `TransactionServiceTests` | Transaction service operations |

| `TransactionValidationTests` | Transaction validation |



\### Run All Backend Tests



From the backend directory:



```powershell

mvn test

```



\### Run an Individual Test Class



Example:



```powershell

mvn -Dtest=TransactionServiceTests test

```



Other examples:



```powershell

mvn -Dtest=TransactionConcurrencyIntegrationTests test

```



```powershell

mvn -Dtest=TransactionLoggingServiceTests test

```



```powershell

mvn -Dtest=TransactionRollbackIntegrationTests test

```



\*\*Testing Note:\*\* Individual test classes and selected concurrency/idempotency scenarios have passed in separate runs. A complete latest full-suite result and the large-scale performance benchmark are not being claimed here.



\---



\## 10. Reliability and Data Integrity



Financial transactions require accurate and consistent account balances.



The application uses the following mechanisms:



\- `@Transactional` for transaction boundaries.

\- Pessimistic locking for account records.

\- Consistent account locking order during transfers.

\- Idempotency keys to prevent duplicate requests.

\- Database uniqueness constraints.

\- Validation before balance updates.

\- Failed transaction tracking.

\- Audit logging.



These mechanisms help protect the system when multiple requests access the same accounts.



\---



\## 11. Security



Security-related features include:



\- Spring Security.

\- JWT-based authentication.

\- BCrypt password hashing.

\- BCrypt PIN hashing.

\- Protected API endpoints.

\- Customer activation codes.

\- Role-based access restrictions.

\- Local configuration for sensitive credentials.



Sensitive configuration values should never be pushed to a public GitHub repository.



\---



\## 12. Future Improvements



Possible future improvements include:



\- Complete large-scale performance benchmarking.

\- More extensive end-to-end testing.

\- Improved monitoring and operational metrics.

\- Additional reporting capabilities.

\- Further security and validation testing.

\- Deployment to a cloud environment.



\---



\## 13. Author



\*\*Developed as a Multi-Threaded Banking Transaction Processing System project.\*\*



\*\*Technology Focus:\*\* Java, Spring Boot, React, MySQL, REST APIs, Database Transactions, Concurrency, and Secure Authentication.



\---



\## 14. Important Notes



\- MySQL Server must be running before starting the backend.

\- Backend must be running before using frontend banking operations.

\- Configure local database credentials before launching the backend.

\- Do not share admin passwords, database passwords, activation codes, or JWT secrets.

\- Do not commit local secret configuration files to GitHub.

\- This project is currently under development.

