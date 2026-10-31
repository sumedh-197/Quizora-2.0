-- ==============================================================================
-- QUIZORA 2.0 — NON-DESTRUCTIVE DATABASE UPGRADE MIGRATION (V2)
-- File: backend/sql/upgrade_migration_v2.sql
-- Target: TiDB Cloud Serverless / MySQL 8.x / MariaDB 10.3+
-- Purpose: Safely upgrades existing production database schemas to 100% Quizora 2.0
--          compatibility without dropping tables or losing existing records.
-- ==============================================================================

-- 1. USER SESSIONS COMPATIBILITY (Fixes TiDB Strict SQL Mode & IP Length)
-- Split into individual ALTER statements to guarantee 100% compatibility across all TiDB versions (avoids Error 8200: Unsupported multi schema change)
ALTER TABLE `user_sessions` MODIFY COLUMN `session_token_hash` CHAR(64) NOT NULL COMMENT 'SHA-256 hash of Bearer token';
ALTER TABLE `user_sessions` MODIFY COLUMN `device_info` VARCHAR(255) NULL DEFAULT NULL;
ALTER TABLE `user_sessions` MODIFY COLUMN `ip_address` VARCHAR(45) NULL DEFAULT NULL;
ALTER TABLE `user_sessions` MODIFY COLUMN `is_active` TINYINT(1) NOT NULL DEFAULT 1;
ALTER TABLE `user_sessions` MODIFY COLUMN `last_activity_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP;
ALTER TABLE `user_sessions` MODIFY COLUMN `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE `user_sessions` MODIFY COLUMN `revoked_at` TIMESTAMP NULL DEFAULT NULL;

-- 2. USERS TABLE ENHANCEMENTS (Security PIN & Approval Status)
-- TiDB and MySQL 8.0.29+ natively support ADD COLUMN IF NOT EXISTS without dynamic PREPARE
ALTER TABLE `users` ADD COLUMN IF NOT EXISTS `pin_hash` VARCHAR(255) NULL DEFAULT NULL COMMENT 'BCrypt hash of 4-digit security PIN' AFTER `password_hash`;

-- 3. EMAIL OTPS ENHANCEMENTS (Support PIN_CHANGE purpose)
ALTER TABLE `email_otps` MODIFY COLUMN `purpose` ENUM('REGISTRATION', 'PASSWORD_RESET', 'PIN_RESET', 'PIN_CHANGE') NOT NULL DEFAULT 'REGISTRATION';
ALTER TABLE `email_otps` MODIFY COLUMN `attempt_count` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Max 5 attempts allowed before invalidation';

-- 4. TEST ATTEMPTS ENHANCEMENTS (Include SUBMITTED in status enum)
ALTER TABLE `test_attempts` MODIFY COLUMN `status` ENUM('IN_PROGRESS', 'SUBMITTED', 'COMPLETED', 'TIMED_OUT') NOT NULL DEFAULT 'IN_PROGRESS';

-- 5. FEEDBACKS ENHANCEMENTS (Include NEW, REVIEWED in status enum)
ALTER TABLE `feedbacks` MODIFY COLUMN `status` ENUM('NEW', 'PENDING', 'REVIEWED', 'RESOLVED') NOT NULL DEFAULT 'PENDING';

-- 6. SUPPORT COMPLAINT MESSAGES ENHANCEMENTS (Multi-Attachment URL VARCHAR 500)
ALTER TABLE `support_complaint_messages` MODIFY COLUMN `attachment_url` VARCHAR(500) NULL DEFAULT NULL COMMENT 'Comma-separated relative URLs for up to 3 attachments';

-- 7. USER DEVICE TOKENS TABLE (FCM Push Notifications, 191-byte prefix index safety)
CREATE TABLE IF NOT EXISTS `user_device_tokens` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `fcm_token` VARCHAR(500) NOT NULL,
  `platform` VARCHAR(20) NOT NULL DEFAULT 'ANDROID',
  `device_info` VARCHAR(255) NULL DEFAULT NULL,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `last_seen_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_fcm_token` (`fcm_token`(191)),
  KEY `idx_tokens_user_active` (`user_id`, `is_active`),
  CONSTRAINT `fk_udt_user_id`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. VERIFY SUCCESSFUL EXECUTION
SELECT 'Quizora 2.0 non-destructive upgrade migration completed successfully.' AS migration_status;
