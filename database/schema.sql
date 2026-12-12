-- Storage Management System - database schema (TDD section 4)
-- Run:  mysql -u root -p < database/schema.sql
-- WARNING: drops and recreates storage_db (all data in it is lost).

DROP DATABASE IF EXISTS storage_db;
CREATE DATABASE storage_db;
USE storage_db;

-- 1. Users
CREATE TABLE users (
    user_id       INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          ENUM('ADMIN', 'OPERATOR') NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'   -- 'PENDING' for self-registered accounts
);

-- 2. Locations
CREATE TABLE locations (
    location_id   INT AUTO_INCREMENT PRIMARY KEY,
    location_code VARCHAR(50) NOT NULL UNIQUE,   -- e.g. "Aisle1-ShelfB-Bin3"
    description   VARCHAR(100)
);

-- 3. Categories
CREATE TABLE categories (
    category_id   INT AUTO_INCREMENT PRIMARY KEY,
    category_name VARCHAR(100) NOT NULL UNIQUE
);

-- 4. Items
CREATE TABLE items (
    item_id       INT AUTO_INCREMENT PRIMARY KEY,
    barcode       VARCHAR(100) NOT NULL UNIQUE,
    item_name     VARCHAR(150) NOT NULL,
    category_id   INT NOT NULL,
    location_id   INT NOT NULL,
    quantity      INT NOT NULL DEFAULT 0,
    min_threshold INT NOT NULL DEFAULT 5,
    FOREIGN KEY (category_id) REFERENCES categories(category_id),
    FOREIGN KEY (location_id) REFERENCES locations(location_id)
);

-- 5. Activity logs
CREATE TABLE activity_logs (
    log_id      INT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50) NOT NULL,
    action_type VARCHAR(50) NOT NULL,            -- 'CHECK_IN', 'CHECK_OUT', 'REASSIGN', ...
    details     VARCHAR(255),
    timestamp   TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------
-- Sample data
-- Default logins:  admin / admin123   (ADMIN)
--                  operator / operator123   (OPERATOR)
-- Change these after first login. New hashes:
--   java -cp build/classes storagemanagementsystem.db.PasswordUtil <password>
-- ---------------------------------------------------------------
INSERT INTO users (username, password_hash, role) VALUES
('admin',    '65536:8uB2W+4RAsJf+RRMM9uirQ==:JTY5FfhZQaDIOv0ypFtXxl/FlvH+fFDNrbPkrfcIz9s=', 'ADMIN'),
('operator', '65536:RwqmgDzx/Oj4m7+QodhCSw==:bk8VYI/tvYXdJCqWIIY8uRUmn1iU+jJB8SYJF8Duom4=', 'OPERATOR');

INSERT INTO locations (location_code, description) VALUES
('Aisle1-ShelfA-Bin1', 'Basement'),
('Aisle1-ShelfB-Bin3', 'Archive'),
('Aisle2-ShelfA-Bin1', 'Workspace');

INSERT INTO categories (category_name) VALUES
('Books'), ('Electronics'), ('RAM'), ('Office Supplies'), ('Safety Equipment');

INSERT INTO items (barcode, item_name, category_id, location_id, quantity, min_threshold) VALUES
('9780134685991', 'Java Programming Book', 1, 1, 25, 5),
('9780134685992', 'Data Structures Guide', 1, 2, 3, 10),
('4050',          '8GB DDR4 RAM',          3, 1, 20, 5),
('5001',          'USB-C Cable',           2, 3, 40, 15),
('6001',          'Safety Gloves',         5, 3, 4, 10);
