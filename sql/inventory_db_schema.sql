-- Inventory Service Database Schema
-- Database: inventory_db

CREATE DATABASE IF NOT EXISTS inventory_db;
USE inventory_db;

CREATE TABLE IF NOT EXISTS products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    INDEX idx_id (id)
);

-- Optional: seed product with id 101 for API example
INSERT INTO products (id, name, stock) VALUES (101, 'Product 101', 100)
ON DUPLICATE KEY UPDATE name = name;
