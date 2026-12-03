\# Multi-Threaded Banking Transaction Processing System



A full-stack banking application built using Java, Spring Boot, React, and MySQL. The system provides separate portals for administrators and customers to manage bank accounts and perform transactions.



It supports deposits, withdrawals, fund transfers, customer activation, transaction history, audit logging, and reports. It also uses database locking and idempotency to maintain data consistency when multiple transactions are processed at the same time.



\## Project Overview



The main goal of this project is to develop a banking system that handles financial transactions reliably, especially when multiple requests are submitted simultaneously.



The application includes:



\- Separate Admin and Customer portals

\- Customer registration and account activation

\- Account creation and management

\- Deposit, withdrawal, and fund transfer

\- Transaction history and audit records

\- Concurrent transaction handling

\- Idempotency to avoid duplicate transactions

\- Admin reports and failed transaction tracking



\*\*Current Status:\*\* Work in Progress



Core banking operations, authentication, transaction handling, audit logging, and several backend test cases have been implemented. Further testing and performance evaluation are ongoing.



\## Technology Stack



| Part | Technology |

|---|---|

| Backend | Java 22, Spring Boot 4.0.1 |

| Frontend | React 19, Vite 8 |

| Database | MySQL 8 |

| ORM | Spring Data JPA, Hibernate |

| Security | Spring Security, JWT |

| Password Hashing | BCrypt |

| API Communication | Axios |

| Build Tool | Maven |

| Testing | JUnit 5, Spring Boot Test |

| IDE | Visual Studio Code |

| Runtime | Node.js 24, npm 11 |



\## Features



\### Admin Portal



Administrators can manage customers, accounts, and banking activities.



\- Admin login

\- Create customers and their first bank account

\- Generate customer activation codes

\- Create additional accounts

\- View customer and account information

\- Monitor successful and failed transactions

\- Access banking reports



\### Customer Activation and Login



New customers need to activate their account before using the Customer Portal.



1\. Admin creates a customer and their first account.

2\. The system generates an activation code valid for 24 hours.

3\. The customer enters their account number and activation code.

4\. After verification, the customer sets a password.

5\. The customer can log in using their account number and password.



The backend also supports PIN setup and PIN-based authentication.



Authentication and security include JWT-based API protection and BCrypt hashing for passwords and PINs.



\### Customer Portal



Customers can:



\- Log in to their account

\- View account details and balances

\- Deposit money

\- Withdraw money

\- Transfer money between accounts

\- View transaction history



\### Banking Transactions



The system supports three main transaction types:



\- \*\*Deposit:\*\* Adds money to an active account after validating the request.

\- \*\*Withdrawal:\*\* Checks the account status, transaction amount, and available balance before processing.

\- \*\*Transfer:\*\* Validates both accounts and transfers money between them.



Transactions are managed using database transactions to prevent incorrect balance updates.



\### Idempotency



Idempotency is implemented for deposit, withdrawal, and transfer requests.



Each request uses an idempotency key:



\- Repeating the same request with the same key returns the original transaction result.

\- Using the same key with different request details is rejected.

\- A unique database constraint helps prevent duplicate transaction records.



This helps avoid duplicate financial operations when a request is retried.



\### Concurrent Transaction Processing



The backend uses Java concurrency configuration and database-level locking to handle simultaneous requests.



Implemented mechanisms include:



\- Configurable thread pool

\- Asynchronous execution configuration

\- Pessimistic locking on account records

\- Consistent account locking order during transfers

\- Transaction management using `@Transactional`



During transfers, accounts are locked in account-number order to reduce the possibility of deadlocks when transfers happen in opposite directions.



\### Transaction Logging and Audit



Transaction and audit records are maintained for tracking banking operations.



The audit information includes:



\- Transaction ID

\- Source and destination account numbers

\- Operation type

\- Thread name

\- Transaction result

\- Execution duration

\- Error category

\- Event timestamp



Failed transactions are also recorded separately for monitoring and debugging.



\### Reports



The Admin Portal includes reports for:



\- Top accounts

\- Failed transactions grouped by reason

\- Daily successful transaction amounts

\- Accounts with activity above a specified threshold

\- Customer transaction history



\## Application Architecture



The application follows a layered architecture.



\*\*Frontend:\*\* React provides the Admin and Customer interfaces and communicates with the backend through REST APIs using Axios.



\*\*Backend:\*\* Spring Boot handles authentication, validation, customer and account management, transaction processing, concurrency, logging, and reports.



\*\*Database:\*\* MySQL stores customer details, accounts, transactions, audit records, and failed transaction information. Spring Data JPA and Hibernate are used for database operations.



\### Request Flow



```text

React Frontend

&#x20;     |

&#x20;     v

&#x20;  Axios API

&#x20;     |

&#x20;     v

Spring Boot Controllers

&#x20;     |

&#x20;     v

&#x20;  Service Layer

&#x20;     |

&#x20;     v

Repository Layer

&#x20;     |

&#x20;     v

&#x20;   MySQL

```



\## Project Structure



The project contains separate backend and frontend applications.



```text

banking-system/

|

|-- docker-compose-rest-spring-boot/

|   |-- src/

|   |   |-- main/

|   |   |   |-- java/

|   |   |   |   |-- com/example/docker\_compose\_rest\_spring\_boot/

|   |   |   |       |-- config/

|   |   |   |       |-- controller/

|   |   |   |       |-- dto/

|   |   |   |       |-- entity/

|   |   |   |       |-- exception/

|   |   |   |       |-- repository/

|   |   |   |       |-- security/

|   |   |   |       |-- service/

|   |   |   |-- resources/

|   |   |-- test/

|   |       |-- java/

|   |-- pom.xml

|   |-- application.example.properties

|

|-- banking-frontend/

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

|   |-- public/

|   |-- index.html

|   |-- package.json

|   |-- vite.config.js

|

|-- README.md

```



\### Backend Packages



| Package | Purpose |

|---|---|

| `config` | Application, CORS, asynchronous execution, and security configuration |

| `controller` | REST API endpoints |

| `dto` | Request and response objects |

| `entity` | Database entities |

| `exception` | Custom exceptions and global exception handling |

| `repository` | Database operations using Spring Data JPA |

| `security` | JWT authentication and related classes |

| `service` | Business logic and transaction processing |



\### Frontend Files



| File | Purpose |

|---|---|

| `AdminPanel.jsx` | Admin interface |

| `CustomerPanel.jsx` | Customer interface |

| `TransactionPanel.jsx` | Transaction interface |

| `App.jsx` | Main React application |

| `api.js` | Backend API communication |

| `App.css` | Application styling |

| `index.css` | Global styling |

| `main.jsx` | React entry point |



\## Database Setup



The application uses MySQL 8.



Create the database:



```sql

CREATE DATABASE banking\_db;

```



The database contains information related to:



\- Customers

\- Bank accounts

\- Banking transactions

\- Customer OTP records

\- Failed transactions

\- Transaction audit records



Spring Data JPA and Hibernate handle database operations. The application uses Hibernate's update mode to synchronize entity changes with the database schema.



\### Backend Configuration



The backend uses a local `application.properties` file for database and security settings.



The repository contains `application.example.properties` as a reference. Create your local configuration using that file and enter your own database credentials and security values.



Do not commit database passwords, admin credentials, or JWT secrets to GitHub.



\## Running the Project



\### Prerequisites



Install the following:



\- Java JDK 22

\- Apache Maven 3.9.11

\- MySQL 8

\- Node.js 24

\- npm

\- Visual Studio Code



Check the installations:



```powershell

java -version

mvn -version

node -v

npm -v

```



\### 1. Open the Project



Open the `banking-system` folder in Visual Studio Code.



\### 2. Start MySQL



Make sure the MySQL server is running and create the database:



```sql

CREATE DATABASE banking\_db;

```



Configure the database connection details in the backend's local `application.properties` file.



\### 3. Run the Backend



Open a terminal in VS Code and navigate to the backend directory:



```powershell

cd "C:\\Users\\Hp\\OneDrive\\Desktop\\banking-system\\docker-compose-rest-spring-boot"

```



Start Spring Boot:



```powershell

mvn spring-boot:run

```



Backend URL:



```text

http://localhost:8080

```



\### 4. Run the Frontend



Open another terminal and navigate to the frontend directory:



```powershell

cd "C:\\Users\\Hp\\OneDrive\\Desktop\\banking-system\\banking-frontend"

```



Install dependencies on the first run:



```powershell

npm install

```



Start the development server:



```powershell

npm run dev

```



Frontend URL:



```text

http://localhost:5173

```



Open `http://localhost:5173` in your browser to use the application.



Keep both backend and frontend terminals running while using the application.



\## Application Workflow



\### Admin



1\. Log in through the Admin Portal.

2\. Create a customer and their first bank account.

3\. Generate the activation code.

4\. Share the activation details with the customer.

5\. Manage customers and accounts.

6\. Monitor transactions and view reports.



\### Customer



1\. Open the Customer Portal.

2\. Enter the account number and activation code.

3\. Set a password after successful activation.

4\. Log in using the account number and password.

5\. View account details and balance.

6\. Deposit, withdraw, or transfer money.

7\. Check transaction history.



\## Testing



The backend uses JUnit 5 and Spring Boot Test.



The test classes cover the following areas:



| Test Class | Purpose |

|---|---|

| `DockerComposeRestSpringBootApplicationTests` | Application context |

| `GlobalExceptionHandlerTests` | Global exception handling |

| `TransactionConcurrencyIntegrationTests` | Concurrent transaction behavior |

| `TransactionLoggingServiceTests` | Transaction logging |

| `TransactionPerformanceBenchmarkTests` | Performance benchmark tests |

| `TransactionRollbackIntegrationTests` | Transaction rollback |

| `TransactionServiceTests` | Transaction service operations |

| `TransactionValidationTests` | Transaction validation |



Run all backend tests from the backend directory:



```powershell

mvn test

```



To run an individual test class:



```powershell

mvn -Dtest=TransactionServiceTests test

```



Other examples:



```powershell

mvn -Dtest=TransactionConcurrencyIntegrationTests test

mvn -Dtest=TransactionLoggingServiceTests test

mvn -Dtest=TransactionRollbackIntegrationTests test

```



Individual test classes and selected concurrency and idempotency scenarios have passed in separate runs. A complete latest full-suite result and large-scale performance benchmark are not claimed here.



\## Data Integrity and Reliability



The application uses several mechanisms to keep account balances and transaction records consistent:



\- `@Transactional` for transaction boundaries

\- Pessimistic locking for account records

\- Consistent locking order during transfers

\- Idempotency keys for duplicate request prevention

\- Database uniqueness constraints

\- Validation before balance updates

\- Failed transaction records and audit logs



These mechanisms help maintain data consistency when multiple requests access the same accounts.



\## Security



Security features implemented in the backend include:



\- Spring Security

\- JWT-based authentication

\- BCrypt password and PIN hashing

\- Protected API endpoints

\- Customer activation codes

\- Role-based access restrictions

\- Local configuration for sensitive credentials



Sensitive configuration values should not be pushed to a public repository.



\## Future Improvements



\- Complete large-scale performance benchmarking

\- More end-to-end testing

\- Improved monitoring and operational metrics

\- Additional reporting features

\- Further security and validation testing

\- Cloud deployment



\## Author



Developed as a Multi-Threaded Banking Transaction Processing System project.



\*\*Technologies:\*\* Java, Spring Boot, React, MySQL, REST APIs, JPA, Database Transactions, Concurrency, and JWT Authentication.



\*\*Project Status:\*\* Work in Progress



