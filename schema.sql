-- ============================================================================
-- Quizora 2.0 - Final Production MySQL Database Schema
-- Database: quizora_db
-- Engine: InnoDB | Charset: utf8mb4 | Collation: utf8mb4_unicode_ci
-- Target: MySQL 8.x
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `quizora_db`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `quizora_db`;

-- Set strict SQL modes for data integrity
SET foreign_key_checks = 0;

-- Drop tables in safe dependency order if re-executing
DROP TABLE IF EXISTS `activity_logs`;
DROP TABLE IF EXISTS `app_versions`;
DROP TABLE IF EXISTS `feedbacks`;
DROP TABLE IF EXISTS `user_device_tokens`;
DROP TABLE IF EXISTS `user_notifications`;
DROP TABLE IF EXISTS `notifications`;
DROP TABLE IF EXISTS `attempt_answers`;
DROP TABLE IF EXISTS `test_attempts`;
DROP TABLE IF EXISTS `test_assignments`;
DROP TABLE IF EXISTS `question_options`;
DROP TABLE IF EXISTS `test_questions`;
DROP TABLE IF EXISTS `questions`;
DROP TABLE IF EXISTS `tests`;
DROP TABLE IF EXISTS `user_sessions`;
DROP TABLE IF EXISTS `email_otps`;
DROP TABLE IF EXISTS `users`;
DROP TABLE IF EXISTS `classes`;

SET foreign_key_checks = 1;

-- ============================================================================
-- 1. CLASSES TABLE
-- Represents academic classes/batches to which students belong.
-- ============================================================================
CREATE TABLE `classes` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `class_name` VARCHAR(100) NOT NULL,
  `academic_year` VARCHAR(30) NOT NULL COMMENT 'e.g. 2025-2026',
  `department` VARCHAR(100) NULL DEFAULT NULL COMMENT 'e.g. Computer Science, IT',
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_class_name_year` (`class_name`, `academic_year`),
  KEY `idx_classes_active` (`is_active`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 2. USERS TABLE
-- Primary identity and profile store for STUDENT and ADMIN roles.
-- Strictly NO TEACHER role. Passwords stored as BCrypt/Argon2 hashes only.
-- ============================================================================
CREATE TABLE `users` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `role` ENUM('STUDENT', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
  `first_name` VARCHAR(50) NOT NULL,
  `middle_name` VARCHAR(50) NULL DEFAULT NULL,
  `last_name` VARCHAR(50) NOT NULL,
  `email` VARCHAR(150) NOT NULL,
  `mobile_number` VARCHAR(20) NOT NULL,
  `location` VARCHAR(100) NOT NULL COMMENT 'City / District / Area',
  `class_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT 'NULL for ADMIN; references classes(id) for STUDENT',
  `password_hash` VARCHAR(255) NOT NULL,
  `is_email_verified` TINYINT(1) NOT NULL DEFAULT 0,
  `approval_status` ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
  `rejection_reason` VARCHAR(255) NULL DEFAULT NULL,
  `status` ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  `approved_by_admin_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `approved_at` TIMESTAMP NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_email` (`email`),
  KEY `idx_users_role_status` (`role`, `approval_status`, `status`),
  KEY `idx_users_class_id` (`class_id`),
  KEY `idx_users_mobile` (`mobile_number`),
  CONSTRAINT `fk_users_class_id`
    FOREIGN KEY (`class_id`) REFERENCES `classes` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT `fk_users_approved_by`
    FOREIGN KEY (`approved_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 3. EMAIL OTPS TABLE
-- Stores verification codes with expiration, one-time usage, and rate limiting.
-- ============================================================================
CREATE TABLE `email_otps` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `email` VARCHAR(150) NOT NULL,
  `otp_hash` VARCHAR(255) NOT NULL COMMENT 'Hashed OTP code or HMAC for security',
  `purpose` ENUM('REGISTRATION', 'PASSWORD_RESET') NOT NULL DEFAULT 'REGISTRATION',
  `is_used` TINYINT(1) NOT NULL DEFAULT 0,
  `attempt_count` TINYINT UNSIGNED NOT NULL DEFAULT 0,
  `expires_at` TIMESTAMP NOT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_otps_email_purpose` (`email`, `purpose`, `is_used`, `expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 4. USER SESSIONS TABLE
-- Supports strict single-device login: when a user logs in on a new device,
-- previous active sessions are revoked or marked inactive.
-- ============================================================================
CREATE TABLE `user_sessions` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `session_token_hash` CHAR(64) NOT NULL COMMENT 'SHA-256 hash of random bearer token',
  `device_info` VARCHAR(255) NULL DEFAULT NULL COMMENT 'e.g. Model, OS, Client Build',
  `ip_address` VARCHAR(45) NULL DEFAULT NULL,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `revoked_at` TIMESTAMP NULL DEFAULT NULL,
  `last_activity_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_session_token_hash` (`session_token_hash`),
  KEY `idx_user_sessions_lookup` (`user_id`, `is_active`),
  CONSTRAINT `fk_user_sessions_user_id`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 5. TESTS TABLE
-- Comprehensive assessment metadata. Strictly NO passing_marks or pass/fail.
-- Schedule modes: FIXED (Start + calculated End) or FLEXIBLE (Window + Duration).
-- ============================================================================
CREATE TABLE `tests` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(150) NOT NULL,
  `description` TEXT NULL DEFAULT NULL,
  `subject` VARCHAR(100) NOT NULL,
  `schedule_mode` ENUM('FIXED', 'FLEXIBLE') NOT NULL,
  `start_time` DATETIME NOT NULL COMMENT 'Fixed test start timestamp OR Flexible window start',
  `end_time` DATETIME NOT NULL COMMENT 'Calculated end timestamp for FIXED or window deadline for FLEXIBLE',
  `duration_minutes` SMALLINT UNSIGNED NOT NULL COMMENT 'Allowed test execution time',
  `total_marks` DECIMAL(6,2) NOT NULL DEFAULT 0.00,
  `negative_mark_per_question` DECIMAL(4,2) NOT NULL DEFAULT 0.00 COMMENT '0.00 if disabled; e.g. 0.25',
  `is_result_published` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '0 = Hidden from students, 1 = Score/details viewable',
  `status` ENUM('DRAFT', 'PUBLISHED', 'COMPLETED', 'ARCHIVED') NOT NULL DEFAULT 'DRAFT',
  `created_by_admin_id` BIGINT UNSIGNED NOT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_tests_status_dates` (`status`, `start_time`, `end_time`),
  KEY `idx_tests_result_published` (`is_result_published`),
  KEY `idx_tests_created_by` (`created_by_admin_id`),
  CONSTRAINT `fk_tests_created_by`
    FOREIGN KEY (`created_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 6. QUESTIONS TABLE
-- Question repository supporting exactly SINGLE_MCQ, MULTI_MCQ, and TRUE_FALSE.
-- Default marks = 1.00.
-- ============================================================================
CREATE TABLE `questions` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `question_type` ENUM('SINGLE_MCQ', 'MULTI_MCQ', 'TRUE_FALSE') NOT NULL,
  `question_text` TEXT NOT NULL,
  `subject` VARCHAR(100) NOT NULL,
  `topic` VARCHAR(100) NULL DEFAULT NULL,
  `difficulty` ENUM('EASY', 'MEDIUM', 'HARD') NOT NULL DEFAULT 'MEDIUM',
  `default_marks` DECIMAL(4,2) NOT NULL DEFAULT 1.00,
  `explanation` TEXT NULL DEFAULT NULL,
  `created_by_admin_id` BIGINT UNSIGNED NOT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_questions_type_subject` (`question_type`, `subject`),
  KEY `idx_questions_difficulty` (`difficulty`),
  CONSTRAINT `fk_questions_created_by`
    FOREIGN KEY (`created_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 7. QUESTION OPTIONS TABLE
-- MCQ has exactly 4 options; TRUE_FALSE has exactly 2 options.
-- Correct answer flag is strictly protected on server.
-- ============================================================================
CREATE TABLE `question_options` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `question_id` BIGINT UNSIGNED NOT NULL,
  `option_text` TEXT NOT NULL,
  `option_order` TINYINT UNSIGNED NOT NULL COMMENT '1 to 4 for MCQ, 1 to 2 for TF',
  `is_correct` TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_question_option_order` (`question_id`, `option_order`),
  KEY `idx_question_options_lookup` (`question_id`, `is_correct`),
  CONSTRAINT `fk_question_options_question_id`
    FOREIGN KEY (`question_id`) REFERENCES `questions` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 8. TEST QUESTIONS LINKING TABLE
-- Associates questions with tests, defining sequence and question weight.
-- ============================================================================
CREATE TABLE `test_questions` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `test_id` BIGINT UNSIGNED NOT NULL,
  `question_id` BIGINT UNSIGNED NOT NULL,
  `question_order` SMALLINT UNSIGNED NOT NULL,
  `marks` DECIMAL(4,2) NOT NULL DEFAULT 1.00,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_test_question` (`test_id`, `question_id`),
  UNIQUE KEY `uk_test_question_order` (`test_id`, `question_order`),
  KEY `idx_test_questions_question` (`question_id`),
  CONSTRAINT `fk_tq_test_id`
    FOREIGN KEY (`test_id`) REFERENCES `tests` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_tq_question_id`
    FOREIGN KEY (`question_id`) REFERENCES `questions` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 9. TEST ASSIGNMENTS TABLE
-- Assigns individual students to tests. Prevents duplicate assignment.
-- ============================================================================
CREATE TABLE `test_assignments` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `test_id` BIGINT UNSIGNED NOT NULL,
  `student_id` BIGINT UNSIGNED NOT NULL,
  `assigned_by_admin_id` BIGINT UNSIGNED NOT NULL,
  `assigned_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_test_student_assignment` (`test_id`, `student_id`),
  KEY `idx_assignments_student` (`student_id`),
  CONSTRAINT `fk_ta_test_id`
    FOREIGN KEY (`test_id`) REFERENCES `tests` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_ta_student_id`
    FOREIGN KEY (`student_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_ta_assigned_by`
    FOREIGN KEY (`assigned_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 10. TEST ATTEMPTS TABLE (Acts as authoritative result store)
-- Strictly enforces one attempt per student per test via UNIQUE constraint.
-- No separate duplicate result table is needed: when status = 'SUBMITTED' or
-- 'TIMED_OUT', this record becomes the permanent authoritative evaluation.
-- Server authoritative for start, deadline, time taken, score, and percentage.
-- Strictly NO pass/fail or passing_marks fields.
-- ============================================================================
CREATE TABLE `test_attempts` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `test_id` BIGINT UNSIGNED NOT NULL,
  `student_id` BIGINT UNSIGNED NOT NULL,
  `status` ENUM('IN_PROGRESS', 'SUBMITTED', 'TIMED_OUT') NOT NULL DEFAULT 'IN_PROGRESS',
  `server_start_time` DATETIME NOT NULL,
  `server_deadline` DATETIME NOT NULL COMMENT 'Strict server deadline after which submission is rejected/auto-timed-out',
  `submission_time` DATETIME NULL DEFAULT NULL,
  `time_taken_seconds` INT UNSIGNED NULL DEFAULT NULL,
  `total_questions` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `answered_count` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `correct_count` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `wrong_count` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `unanswered_count` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `total_marks` DECIMAL(6,2) NOT NULL DEFAULT 0.00,
  `score` DECIMAL(6,2) NULL DEFAULT NULL COMMENT 'Calculated strictly by server',
  `percentage` DECIMAL(5,2) NULL DEFAULT NULL COMMENT 'Calculated strictly by server',
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_student_test_attempt` (`test_id`, `student_id`),
  KEY `idx_attempts_student_status` (`student_id`, `status`),
  KEY `idx_attempts_deadline` (`status`, `server_deadline`),
  CONSTRAINT `fk_attempts_test_id`
    FOREIGN KEY (`test_id`) REFERENCES `tests` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT `fk_attempts_student_id`
    FOREIGN KEY (`student_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 11. ATTEMPT ANSWERS TABLE
-- Stores student selected option(s) per question during the test.
-- selected_option_ids stores JSON array of option IDs (e.g. [12] or [14, 15]).
-- is_correct and marks_awarded are calculated strictly server-side upon submit.
-- ============================================================================
CREATE TABLE `attempt_answers` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `attempt_id` BIGINT UNSIGNED NOT NULL,
  `question_id` BIGINT UNSIGNED NOT NULL,
  `selected_option_ids` JSON NULL DEFAULT NULL COMMENT 'JSON array of selected question_options.id',
  `is_answered` TINYINT(1) NOT NULL DEFAULT 0,
  `is_marked_for_review` TINYINT(1) NOT NULL DEFAULT 0,
  `is_correct` TINYINT(1) NULL DEFAULT NULL COMMENT 'Server calculated only upon final evaluation',
  `marks_awarded` DECIMAL(4,2) NULL DEFAULT NULL COMMENT 'Server calculated: positive marks or negative deduction',
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_attempt_question` (`attempt_id`, `question_id`),
  KEY `idx_attempt_answers_review` (`attempt_id`, `is_marked_for_review`),
  CONSTRAINT `fk_aa_attempt_id`
    FOREIGN KEY (`attempt_id`) REFERENCES `test_attempts` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_aa_question_id`
    FOREIGN KEY (`question_id`) REFERENCES `questions` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 12. NOTIFICATIONS TABLE
-- Stores system and announcement notices for broadcast or targeted users.
-- ============================================================================
CREATE TABLE `notifications` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(150) NOT NULL,
  `message` TEXT NOT NULL,
  `category` ENUM('TEST', 'RESULT', 'ACCOUNT', 'ANNOUNCEMENT', 'SYSTEM') NOT NULL DEFAULT 'SYSTEM',
  `target_role` ENUM('ALL', 'STUDENT', 'ADMIN') NOT NULL DEFAULT 'ALL',
  `created_by_admin_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_notifications_role_created` (`target_role`, `created_at`),
  CONSTRAINT `fk_notif_created_by`
    FOREIGN KEY (`created_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 13. USER NOTIFICATIONS TABLE
-- Tracks individual recipient delivery and read/unread status.
-- ============================================================================
CREATE TABLE `user_notifications` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `notification_id` BIGINT UNSIGNED NOT NULL,
  `is_read` TINYINT(1) NOT NULL DEFAULT 0,
  `read_at` TIMESTAMP NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_notification` (`user_id`, `notification_id`),
  KEY `idx_user_notif_read` (`user_id`, `is_read`),
  CONSTRAINT `fk_un_user_id`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_un_notification_id`
    FOREIGN KEY (`notification_id`) REFERENCES `notifications` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 14. FEEDBACKS TABLE
-- Feedback submitted by students with rating and status tracking for admin review.
-- ============================================================================
CREATE TABLE `feedbacks` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `student_id` BIGINT UNSIGNED NOT NULL,
  `category` ENUM('TEST_EXPERIENCE', 'APP_PERFORMANCE', 'QUESTION_ERROR', 'GENERAL') NOT NULL DEFAULT 'GENERAL',
  `rating` TINYINT UNSIGNED NOT NULL COMMENT '1 to 5 stars',
  `message` TEXT NOT NULL,
  `status` ENUM('NEW', 'REVIEWED', 'RESOLVED') NOT NULL DEFAULT 'NEW',
  `admin_reply` TEXT NULL DEFAULT NULL,
  `resolved_by_admin_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `resolved_at` TIMESTAMP NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_feedbacks_status` (`status`, `created_at`),
  KEY `idx_feedbacks_student` (`student_id`),
  CONSTRAINT `fk_feedbacks_student_id`
    FOREIGN KEY (`student_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_feedbacks_admin_id`
    FOREIGN KEY (`resolved_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 15. APP VERSIONS TABLE
-- Mandatory and soft update management for Android clients.
-- ============================================================================
CREATE TABLE `app_versions` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `platform` VARCHAR(20) NOT NULL DEFAULT 'ANDROID',
  `current_version` VARCHAR(20) NOT NULL COMMENT 'e.g. 2.0.0',
  `minimum_supported_version` VARCHAR(20) NOT NULL COMMENT 'e.g. 2.0.0',
  `is_force_update_required` TINYINT(1) NOT NULL DEFAULT 0,
  `update_url` VARCHAR(255) NOT NULL,
  `release_notes` TEXT NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_platform` (`platform`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 16. ACTIVITY LOGS TABLE
-- Audit trail for key administrative and security actions.
-- Passwords, tokens, and OTP codes are strictly excluded from logging.
-- ============================================================================
CREATE TABLE `activity_logs` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `action` VARCHAR(60) NOT NULL COMMENT 'e.g. USER_LOGIN, STUDENT_APPROVED, TEST_PUBLISHED, RESULT_PUBLISHED',
  `entity_type` VARCHAR(40) NULL DEFAULT NULL COMMENT 'e.g. USER, TEST, QUESTION, ATTEMPT',
  `entity_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `details` JSON NULL DEFAULT NULL COMMENT 'Non-sensitive contextual metadata',
  `ip_address` VARCHAR(45) NULL DEFAULT NULL,
  `user_agent` VARCHAR(255) NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_activity_user_action` (`user_id`, `action`),
  KEY `idx_activity_entity` (`entity_type`, `entity_id`),
  KEY `idx_activity_created_at` (`created_at`),
  CONSTRAINT `fk_activity_user_id`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL
-- ============================================================================
-- 17. USER DEVICE TOKENS TABLE (FCM Push Notifications)
-- Stores client registration tokens with unique constraint to prevent
-- cross-account delivery on shared devices.
-- ============================================================================
CREATE TABLE `user_device_tokens` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `fcm_token` VARCHAR(255) NOT NULL,
  `platform` VARCHAR(20) NOT NULL DEFAULT 'ANDROID',
  `device_info` VARCHAR(255) NULL DEFAULT NULL,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `last_seen_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_fcm_token` (`fcm_token`),
  KEY `idx_tokens_user_active` (`user_id`, `is_active`),
  CONSTRAINT `fk_udt_user_id`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SEED DATA (Only baseline required seed data)
-- ============================================================================

-- 1. Baseline App Version Control
INSERT INTO `app_versions` (`platform`, `current_version`, `minimum_supported_version`, `is_force_update_required`, `update_url`, `release_notes`)
VALUES ('ANDROID', '2.0.0', '2.0.0', 0, 'https://play.google.com/store/apps/details?id=com.quizora.app', 'Quizora 2.0 Native Release');

-- 2. Initial Academic Classes
INSERT INTO `classes` (`class_name`, `academic_year`, `department`, `is_active`) VALUES
('BCA - First Year', '2025-2026', 'Computer Science', 1),
('BCA - Second Year', '2025-2026', 'Computer Science', 1),
('BCA - Third Year', '2025-2026', 'Computer Science', 1);

-- 3. Default System Administrator
-- Uses standard BCrypt hash placeholder for initial deployment setup.
-- MUST be updated on first server deployment.
INSERT INTO `users` (
  `id`, `role`, `first_name`, `middle_name`, `last_name`, `email`, `mobile_number`,
  `location`, `class_id`, `password_hash`, `is_email_verified`, `approval_status`, `status`
) VALUES (
  1,
  'ADMIN',
  'System',
  NULL,
  'Administrator',
  'admin@quizora.com',
  '9999999999',
  'HQ Operations',
  NULL,
  '$2y$12$e8F0sM8n4K7b8YjQ0l4FDeE1bS6c7B5vP9h7XyQ2wK4tO9p1qA2eO', -- Secure BCrypt hash placeholder
  1,
  'APPROVED',
  'ACTIVE'
);
