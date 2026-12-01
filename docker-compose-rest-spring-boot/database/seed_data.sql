
-- NEWGEN BANKING SYSTEM
-- Sample seed data
-- Run after ddl.sql on a fresh database

USE banking_db;

INSERT INTO customer (customer_id, name, email, phone) VALUES
(1, 'Aarav Sharma', 'aarav@example.com', '9876500001'),
(2, 'Diya Verma', 'diya@example.com', '9876500002'),
(3, 'Kabir Singh', 'kabir@example.com', '9876500003'),
(4, 'Meera Gupta', 'meera@example.com', '9876500004'),
(5, 'Arjun Patel', 'arjun@example.com', '9876500005');

INSERT INTO account
(account_id, customer_id, account_number, balance, status) VALUES
(1, 1, 'ACC1001', 10000.00, 'ACTIVE'),
(2, 1, 'ACC1002', 25000.00, 'ACTIVE'),
(3, 2, 'ACC2001', 15000.00, 'ACTIVE'),
(4, 3, 'ACC3001', 30000.00, 'ACTIVE'),
(5, 4, 'ACC4001', 5000.00, 'ACTIVE'),
(6, 5, 'ACC5001', 20000.00, 'ACTIVE');

-- Reset auto-increment counters after explicit IDs
ALTER TABLE customer AUTO_INCREMENT = 6;
ALTER TABLE account AUTO_INCREMENT = 7;
