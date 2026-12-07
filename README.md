MULTI-THREADED BANKING TRANSACTION PROCESSING SYSTEM



This is a full-stack banking application developed using Java, Spring Boot, React and MySQL. The application has two separate panels: Admin Panel and Customer Panel.



The admin can create customers, manage bank accounts, check transactions and view reports. Customers can activate their accounts, log in, check their balances and perform banking operations such as deposits, withdrawals and fund transfers.



The main focus of this project is to handle banking transactions correctly, even when multiple requests are made at the same time. It uses database locking, transaction management and idempotency to avoid duplicate transactions and maintain correct account balances.



PROJECT STATUS



Work in Progress



TECH STACK



Backend: Java 22, Spring Boot 4.0.1

Frontend: React 19, Vite 8

Database: MySQL 8

ORM: Spring Data JPA and Hibernate

Build Tool: Maven

Security: Spring Security, JWT and BCrypt

API Communication: Axios

Testing: JUnit 5 and Spring Boot Test

IDE: Visual Studio Code

Runtime: Node.js 24 and npm 11



FEATURES IMPLEMENTED



1\. ADMIN PANEL



The Admin Panel is used to manage customers, accounts and banking activities.



Admin can:



\- Log in to the admin portal.

\- Create new customers.

\- Create the first bank account for a customer.

\- Generate an activation code for new customers.

\- Create additional accounts for existing customers.

\- View customer details and account information.

\- Check successful transactions.

\- View failed transactions and their reasons.

\- Access banking reports.



When a new customer is created, the system generates an account number and an activation code. The activation code is valid for 24 hours.



2\. CUSTOMER ACTIVATION AND LOGIN



Customers need to activate their account before using the Customer Panel.



The activation process is:



1\. Admin creates a customer and their first bank account.

2\. The system generates an activation code.

3\. The customer enters their account number and activation code.

4\. After verification, the customer sets a password.

5\. The customer can then log in using their account number and password.



The backend also supports PIN setup and PIN-based authentication.



Passwords and PINs are hashed using BCrypt. JWT is used to protect authenticated API requests.



3\. CUSTOMER PANEL



After login, customers can:



\- View their account details.

\- Check account balances.

\- Deposit money.

\- Withdraw money.

\- Transfer money to another account.

\- View their transaction history.



Customers can also have multiple bank accounts linked to their profile.



4\. BANKING TRANSACTIONS



The application supports three main types of transactions.



Deposit:

Adds money to an active bank account after validating the request.



Withdrawal:

Before withdrawing money, the backend checks whether the account exists, whether it is active and whether sufficient balance is available.



Fund Transfer:

Allows customers to transfer money from one account to another using the receiver's account number. Both accounts are validated before processing the transfer.



The transaction operations use database transactions to maintain consistency and prevent incorrect balance updates.



5\. IDEMPOTENCY AND DUPLICATE TRANSACTION PREVENTION



Idempotency is implemented for deposits, withdrawals and fund transfers.



Each request contains an idempotency key.



\- If the same request is submitted again with the same key, the original transaction result is returned.

\- If the same key is used with different request details, the request is rejected.

\- A unique database constraint is used to protect transaction keys.



This prevents the same banking operation from being processed more than once when a request is retried.



6\. MULTI-THREADING AND CONCURRENCY



The backend is configured to handle multiple transaction requests.



The following mechanisms are used:



\- Configurable Java thread pool.

\- Asynchronous execution configuration.

\- Pessimistic locking on account records.

\- Consistent account locking order during transfers.

\- Spring transaction management using @Transactional.



During fund transfers, accounts are locked in account-number order. This helps reduce deadlock situations when two transfers happen in opposite directions at the same time.



7\. TRANSACTION LOGGING AND AUDIT



The application maintains transaction logs and audit records to keep track of banking activities.



The audit records contain:



\- Transaction ID.

\- Source account number.

\- Destination account number.

\- Operation type.

\- Thread name.

\- Transaction result.

\- Execution duration.

\- Error category.

\- Event timestamp.



Failed transactions are also stored separately with their failure details. These records help in checking transaction failures and debugging problems.



8\. REPORTS AND ANALYTICS



The Admin Panel provides five types of reports.



Top Accounts:

Shows accounts with the highest transaction activity.



Failed Transactions:

Displays failed transactions grouped by their failure reason.



Daily Transaction Summary:

Shows successful transaction amounts and activity for each day.



High Activity Accounts:

Finds accounts whose transaction activity is above a specified threshold.



Customer Transaction History:

Displays transaction history for a customer.



9\. APPLICATION ARCHITECTURE



The project follows a layered architecture.



Frontend:

React is used to build the Admin and Customer Panels. Axios is used to send requests to the backend.



Controller Layer:

Receives API requests from the frontend.



Service Layer:

Contains the main application logic, including authentication, account management and transaction processing.



Repository Layer:

Handles database operations using Spring Data JPA.



Entity Layer:

Contains the classes that represent database tables.



DTO Layer:

Contains request and response classes used for API communication.



Database:

MySQL stores customer details, bank accounts, transactions, failed transaction records and audit information.



Request Flow:



React Frontend

&#x20;     |

&#x20;     v

Axios API

&#x20;     |

&#x20;     v

Spring Boot Controllers

&#x20;     |

&#x20;     v

Service Layer

&#x20;     |

&#x20;     v

Repository Layer

&#x20;     |

&#x20;     v

MySQL Database



10\. PROJECT STRUCTURE



The project has two main folders: one for the Spring Boot backend and another for the React frontend.



banking-system/

|

|-- docker-compose-rest-spring-boot/

|   |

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

|   |   |   |

|   |   |   |-- resources/

|   |   |

|   |   |-- test/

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



Backend Package Details:



config: Contains application, CORS, asynchronous execution and security configuration.



controller: Contains REST API controllers.



dto: Contains request and response classes.



entity: Contains database entity classes.



exception: Contains custom exceptions and global exception handling.



repository: Handles database operations.



security: Contains JWT and authentication-related classes.



service: Contains business logic and transaction processing.



Frontend Files:



AdminPanel.jsx: Admin interface.



CustomerPanel.jsx: Customer interface.



TransactionPanel.jsx: Banking transaction interface.



App.jsx: Main React application.



api.js: Handles communication with backend APIs.



App.css and index.css: Application styling.



main.jsx: Entry point of the React application.



11\. DATABASE SETUP AND CONFIGURATION



The application uses MySQL 8.



First, start MySQL Server and create the database.



CREATE DATABASE banking\_db;



The database stores information related to:



\- Customers

\- Bank accounts

\- Banking transactions

\- Customer OTP records

\- Failed transactions

\- Transaction audit records



Spring Data JPA and Hibernate are used for database operations. Hibernate is configured to update the database schema based on the application entities.



Backend Configuration:



The backend uses a local application.properties file for database and security settings.



The project contains an application.example.properties file as a reference. Create your own application.properties using this example and add your local database username, password and required security values.



The actual application.properties file is kept out of Git so that database credentials and JWT secrets are not uploaded to GitHub.



12\. RUNNING THE APPLICATION



Requirements:



\- Java JDK 22

\- Apache Maven 3.9.11

\- MySQL 8

\- Node.js 24

\- npm

\- Visual Studio Code



Check the installed versions:



java -version

mvn -version

node -v

npm -v



STARTING THE BACKEND



Open the project in Visual Studio Code.



Open a terminal and go to the backend folder:



cd "C:\\Users\\Hp\\OneDrive\\Desktop\\banking-system\\docker-compose-rest-spring-boot"



Start the Spring Boot application:



mvn spring-boot:run



The backend runs at:



http://localhost:8080



STARTING THE FRONTEND



Open another terminal and go to the frontend folder:



cd "C:\\Users\\Hp\\OneDrive\\Desktop\\banking-system\\banking-frontend"



Install dependencies:



npm install



Start the React application:



npm run dev



The frontend runs at:



http://localhost:5173



Open this URL in your browser to use the application.



Both the backend and frontend terminals should remain running while using the application.



13\. APPLICATION WORKFLOW



Admin Workflow:



1\. Admin logs in.

2\. Creates a customer and the first bank account.

3\. Gets the generated account number and activation code.

4\. Shares the activation details with the customer.

5\. Manages customers and accounts.

6\. Checks transactions and reports.



Customer Workflow:



1\. Customer opens the Customer Panel.

2\. Enters the account number and activation code.

3\. Sets a password after successful verification.

4\. Logs in using the account number and password.

5\. Checks account details and balance.

6\. Performs deposits, withdrawals or transfers.

7\. Views transaction history.



14\. TESTING



JUnit 5 and Spring Boot Test are used for backend testing.



The project contains test classes for different parts of the application.



DockerComposeRestSpringBootApplicationTests:

Tests application context loading.



GlobalExceptionHandlerTests:

Tests global exception handling.



TransactionConcurrencyIntegrationTests:

Tests concurrent transaction operations.



TransactionLoggingServiceTests:

Tests transaction logging.



TransactionPerformanceBenchmarkTests:

Contains performance benchmark tests.



TransactionRollbackIntegrationTests:

Tests transaction rollback behaviour.



TransactionServiceTests:

Tests transaction service operations.



TransactionValidationTests:

Tests transaction validation.



To run all backend tests, open the backend folder in the terminal and execute:



mvn test



To run an individual test class:



mvn -Dtest=TransactionServiceTests test



Other test commands:



mvn -Dtest=TransactionConcurrencyIntegrationTests test



mvn -Dtest=TransactionLoggingServiceTests test



mvn -Dtest=TransactionRollbackIntegrationTests test



Individual test classes and selected concurrency and idempotency scenarios have passed in separate runs. A latest complete full-suite result and large-scale performance benchmark are not being claimed.



15\. FUTURE IMPROVEMENTS



\- Complete large-scale performance testing.

\- Add more end-to-end test cases.

\- Improve application monitoring.

\- Add more reports.

\- Perform further security testing.

\- Deploy the application to a cloud environment.



AUTHOR



Developed as a Multi-Threaded Banking Transaction Processing System project.



Technologies Used: Java, Spring Boot, React, MySQL, REST APIs, Spring Data JPA, JWT and JUnit 5.



Project status: Work in Progress.

