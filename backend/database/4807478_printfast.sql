-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: fdb1028.awardspace.net
-- Generation Time: Dec 07, 2026 at 11:36 AM
-- Server version: 8.0.32
-- PHP Version: 8.1.34

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `4807478_printfast`
--

-- --------------------------------------------------------

--
-- Table structure for table `print_requests`
--

CREATE TABLE `print_requests` (
  `request_id` int NOT NULL,
  `requester_id` int NOT NULL,
  `document_title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `page_count` int NOT NULL,
  `copies` int NOT NULL,
  `print_mode` enum('black_and_white','colour') COLLATE utf8mb4_unicode_ci NOT NULL,
  `file_path` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('pending','in_progress','ready') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'pending',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted_at` datetime DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data for table `print_requests`
--

INSERT INTO `print_requests` (`request_id`, `requester_id`, `document_title`, `page_count`, `copies`, `print_mode`, `file_path`, `status`, `created_at`, `deleted_at`) VALUES
(1, 1, 'Lecture Notes Week 1 (Revised)', 14, 5, 'colour', 'uploads/req_1_1796638956_eb872f3c3c93.pdf', 'ready', '2026-12-07 10:22:36', NULL),
(2, 1, 'Lab Sheet Draft', 4, 10, 'colour', 'uploads/req_1_1796638958_efbcdb6ff0b5.pdf', 'pending', '2026-12-07 10:22:38', '2026-12-07 10:22:40'),
(3, 1, 'Learning material', 100, 3, 'black_and_white', 'uploads/req_1_1796640573_93281b9afcb0.pdf', 'ready', '2026-12-07 10:49:33', NULL),
(4, 4, 'Ignite bootcamp', 1, 80, 'colour', 'uploads/req_4_1796642734_75c825e6d6bf.pdf', 'in_progress', '2026-12-07 11:25:34', NULL),
(5, 4, 'Bootcamp platform', 1, 30, 'black_and_white', 'uploads/req_4_1796642796_d3d096ec3a61.pdf', 'pending', '2026-12-07 11:26:36', '2026-12-07 11:28:05'),
(6, 4, 'Workplace Environment', 20, 60, 'black_and_white', 'uploads/req_4_1796642841_f7f014ee5e8b.pdf', 'pending', '2026-12-07 11:27:21', NULL);

-- --------------------------------------------------------

--
-- Table structure for table `users`
--

CREATE TABLE `users` (
  `user_id` int NOT NULL,
  `full_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `role` enum('staff_requester','print_operator') COLLATE utf8mb4_unicode_ci NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data for table `users`
--

INSERT INTO `users` (`user_id`, `full_name`, `username`, `password_hash`, `role`) VALUES
(1, 'Campus Staff Member', 'staff_requester', '$2b$10$Meeda9HujaCGcL2wP.rewuQi7B2O0Ai8XHbTT.LGcXDLU/TskrYyK', 'staff_requester'),
(2, 'Print Centre Operator', 'print_operator', '$2b$10$efWYMHkHCwFiWVtIOqN2GOhknYdE7pnYZeG53Ew5ayRxi5WvY4zTS', 'print_operator'),
(3, 'Verified Staff Two', 'staff_verify_424b84', '$2y$12$M9lLK7CQ2pLxaZmwrg4pruUQPz7wo5coTubLWY4b4JVBRRZABcJw2', 'staff_requester'),
(4, 'Irene Pedos', 'irenep', '$2y$12$.vkaynR0c8wsE.RavOMnYu9uxYo8QjMO2MRUa0ipFQun37NkaE0CG', 'staff_requester');

--
-- Indexes for dumped tables
--

--
-- Indexes for table `print_requests`
--
ALTER TABLE `print_requests`
  ADD PRIMARY KEY (`request_id`),
  ADD KEY `idx_print_requests_requester` (`requester_id`),
  ADD KEY `idx_print_requests_deleted_at` (`deleted_at`);

--
-- Indexes for table `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`user_id`),
  ADD UNIQUE KEY `uk_users_username` (`username`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `print_requests`
--
ALTER TABLE `print_requests`
  MODIFY `request_id` int NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

--
-- AUTO_INCREMENT for table `users`
--
ALTER TABLE `users`
  MODIFY `user_id` int NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- Constraints for dumped tables
--

--
-- Constraints for table `print_requests`
--
ALTER TABLE `print_requests`
  ADD CONSTRAINT `fk_print_requests_requester` FOREIGN KEY (`requester_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
