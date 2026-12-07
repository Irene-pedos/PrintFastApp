-- PrintFast MySQL Schema & Seed Script
-- Compatible with MySQL 5.7+ / 8.0+ / MariaDB (AwardSpace)
-- Rule: Hard deletes and cascading deletes are prohibited.
-- Cancellation sets deleted_at while keeping row, uploaded file, and requester relationship.

SET NAMES utf8mb4;
SET time_zone = '+00:00';

CREATE TABLE IF NOT EXISTS users (
    user_id INT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(100) NOT NULL,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('staff_requester', 'print_operator') NOT NULL,
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_users_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS print_requests (
    request_id INT NOT NULL AUTO_INCREMENT,
    requester_id INT NOT NULL,
    document_title VARCHAR(255) NOT NULL,
    page_count INT NOT NULL,
    copies INT NOT NULL,
    print_mode ENUM('black_and_white', 'colour') NOT NULL,
    file_path VARCHAR(255) NOT NULL,
    status ENUM('pending', 'in_progress', 'ready') NOT NULL DEFAULT 'pending',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at DATETIME NULL DEFAULT NULL,
    PRIMARY KEY (request_id),
    KEY idx_print_requests_requester (requester_id),
    KEY idx_print_requests_deleted_at (deleted_at),
    CONSTRAINT fk_print_requests_requester
        FOREIGN KEY (requester_id) REFERENCES users (user_id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Exactly two preconfigured accounts, one per role:
-- 1) staff_requester / Staff@2026
-- 2) print_operator / Operator@2026
INSERT INTO users (full_name, username, password_hash, role) VALUES
    ('Campus Staff Member', 'staff_requester', '$2b$10$Meeda9HujaCGcL2wP.rewuQi7B2O0Ai8XHbTT.LGcXDLU/TskrYyK', 'staff_requester'),
    ('Print Centre Operator', 'print_operator', '$2b$10$efWYMHkHCwFiWVtIOqN2GOhknYdE7pnYZeG53Ew5ayRxi5WvY4zTS', 'print_operator')
ON DUPLICATE KEY UPDATE
    full_name = VALUES(full_name),
    password_hash = VALUES(password_hash),
    role = VALUES(role);
