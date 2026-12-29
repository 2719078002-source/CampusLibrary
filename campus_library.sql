-- Campus Library Borrowing System assessment schema and seed data
-- Candidate: Zhangxuanming (stu0253027)
-- Generated: 29 December 2026
-- Use only with a NEW assessment database. Do not run this seed script against real user data.
-- Demonstration accounts: student / Library123! and admin / Admin123! (local assessment only).

CREATE DATABASE IF NOT EXISTS campus_library CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE campus_library;
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(120) NOT NULL,
  role VARCHAR(10) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS books (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  isbn VARCHAR(20) NOT NULL UNIQUE,
  title VARCHAR(180) NOT NULL,
  author VARCHAR(140) NOT NULL,
  category VARCHAR(60) NOT NULL,
  publisher VARCHAR(120) NOT NULL,
  publication_year INT NOT NULL,
  location VARCHAR(40) NOT NULL,
  total_copies INT NOT NULL CHECK(total_copies >= 0),
  available_copies INT NOT NULL CHECK(available_copies >= 0),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS loans (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL, book_id BIGINT NOT NULL,
  borrowed_at DATE NOT NULL, due_at DATE NOT NULL, returned_at DATE NULL,
  status VARCHAR(12) NOT NULL,
  CONSTRAINT fk_loans_user FOREIGN KEY(user_id) REFERENCES users(id),
  CONSTRAINT fk_loans_book FOREIGN KEY(book_id) REFERENCES books(id),
  INDEX idx_loans_status(status), INDEX idx_loans_user(user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reservations (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL, book_id BIGINT NOT NULL,
  reserved_at DATE NOT NULL, status VARCHAR(12) NOT NULL,
  CONSTRAINT fk_res_user FOREIGN KEY(user_id) REFERENCES users(id),
  CONSTRAINT fk_res_book FOREIGN KEY(book_id) REFERENCES books(id),
  INDEX idx_res_user(user_id), INDEX idx_res_status(status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS activity_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NULL, action VARCHAR(60) NOT NULL,
  details VARCHAR(300) NOT NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_log_user FOREIGN KEY(user_id) REFERENCES users(id)
) ENGINE=InnoDB;

INSERT INTO users(id,username,password_hash,full_name,email,role) VALUES
(1,'student','120000:4Azk4Orz4xrcGZBMY+V1dQ==:Aga0PWRQMLkblYSTHcMZV27hd3i16oWN7G2cEBhC+2U=','Xuanming Zhang','stu0253027@cgt.bitzh.edu.cn','STUDENT'),
(2,'admin','120000:W9pPJA7P4jncXzhq8pbtmA==:HSFQKe85eYl/1zXetKSt+FSbO4z3Ug+QtJTuQYQxewU=','Na Han','na.han@cgt.bitzh.edu.cn','ADMIN');

INSERT INTO books(id,isbn,title,author,category,publisher,publication_year,location,total_copies,available_copies) VALUES
(1,'9780132350884','Clean Code','Robert C. Martin','Software Engineering','Prentice Hall',2008,'A-03-12',4,3),
(2,'9780201633610','Design Patterns','Erich Gamma et al.','Software Engineering','Addison-Wesley',1994,'A-03-14',3,2),
(3,'9780078022159','Database System Concepts','Abraham Silberschatz','Databases','McGraw-Hill',2019,'B-01-06',3,3),
(4,'9780132126953','Computer Networking: A Top-Down Approach','James Kurose','Networks','Pearson',2021,'B-04-02',2,0),
(5,'9780262033848','Introduction to Algorithms','Thomas H. Cormen','Algorithms','MIT Press',2009,'C-02-09',4,3),
(6,'9780133943030','Software Engineering','Ian Sommerville','Software Engineering','Pearson',2015,'A-03-02',5,5),
(7,'9780135957059','The Pragmatic Programmer','David Thomas','Software Engineering','Addison-Wesley',2019,'A-02-11',2,2),
(8,'9781119800361','Operating System Concepts','Abraham Silberschatz','Operating Systems','Wiley',2020,'C-01-04',3,3),
(9,'9780134610993','Artificial Intelligence: A Modern Approach','Stuart Russell','Artificial Intelligence','Pearson',2021,'D-03-08',2,2),
(10,'9781491910771','Head First Java','Kathy Sierra','Programming','O''Reilly',2022,'A-01-01',4,4),
(11,'9780134685991','Effective Java','Joshua Bloch','Programming','Addison-Wesley',2018,'A-01-08',3,3),
(12,'9781491950357','Learning SQL','Alan Beaulieu','Databases','O''Reilly',2020,'B-01-11',2,2);

INSERT INTO loans(id,user_id,book_id,borrowed_at,due_at,returned_at,status) VALUES
(1,1,5,'2026-12-19','2027-01-02',NULL,'ACTIVE'),
(2,1,2,'2026-11-19','2026-12-03','2026-12-01','RETURNED');

INSERT INTO activity_log(id,user_id,action,details) VALUES
(1,1,'SYSTEM_INITIALISED','Initial catalogue and demonstration accounts created');
