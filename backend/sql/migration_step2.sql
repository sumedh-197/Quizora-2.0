-- ==============================================================================
-- QUIZORA 2.0 — INCREMENTAL SAFE DATABASE MIGRATION SCRIPT (STEP 2)
-- For existing databases upgrading from Quizora 1.x.
-- Safely applies schema enhancements without losing historical test records.
-- Target Database: MySQL 8.x / MariaDB (InnoDB, utf8mb4)
-- ==============================================================================
-- NOTE FOR PHPMYADMIN: Select your database in the left sidebar before importing.
-- Do not uncomment USE if your database has a host prefix (e.g. if0_xxxxxxxx).
-- USE `quizora_db`;

-- 1. USERS TABLE ENHANCEMENTS
-- Add secure PIN hash column if not already present
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'pin_hash';
SET @stmt = IF(@col_exists = 0, 
    'ALTER TABLE `users` ADD COLUMN `pin_hash` VARCHAR(255) NULL DEFAULT NULL COMMENT \'Secure BCrypt hash of 4-6 digit security PIN\' AFTER `password_hash`;', 
    'SELECT "Column pin_hash already exists on users";');
PREPARE exec_sql FROM @stmt;
EXECUTE exec_sql;
DEALLOCATE PREPARE exec_sql;

-- Add indexes on users.approval_status and users.status if missing
SET @idx_exists = 0;
SELECT COUNT(*) INTO @idx_exists FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND INDEX_NAME = 'idx_users_approval_status';
SET @stmt = IF(@idx_exists = 0, 
    'ALTER TABLE `users` ADD KEY `idx_users_approval_status` (`approval_status`);', 
    'SELECT "Index idx_users_approval_status already exists";');
PREPARE exec_sql FROM @stmt;
EXECUTE exec_sql;
DEALLOCATE PREPARE exec_sql;

-- 2. EMAIL OTPS TABLE ENHANCEMENTS
-- Update purpose ENUM to include PIN_RESET and PIN_CHANGE
ALTER TABLE `email_otps` 
  MODIFY COLUMN `purpose` ENUM('REGISTRATION', 'PASSWORD_RESET', 'PIN_RESET', 'PIN_CHANGE') 
  NOT NULL DEFAULT 'REGISTRATION';

-- 3. TESTS TABLE ENHANCEMENTS
-- Add result_mode ENUM('INSTANT', 'MANUAL')
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tests' AND COLUMN_NAME = 'result_mode';
SET @stmt = IF(@col_exists = 0, 
    'ALTER TABLE `tests` ADD COLUMN `result_mode` ENUM(\'INSTANT\', \'MANUAL\') NOT NULL DEFAULT \'MANUAL\' COMMENT \'INSTANT auto-publishes on submit; MANUAL requires admin trigger\' AFTER `negative_mark_per_question`, ADD KEY `idx_tests_result_mode` (`result_mode`);', 
    'SELECT "Column result_mode already exists on tests";');
PREPARE exec_sql FROM @stmt;
EXECUTE exec_sql;
DEALLOCATE PREPARE exec_sql;

-- 4. STUDENT GROUPS TABLE (Cross-class grouping)
CREATE TABLE IF NOT EXISTS `student_groups` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `group_name` VARCHAR(120) NOT NULL,
  `description` VARCHAR(255) NULL DEFAULT NULL,
  `status` ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  `created_by_admin_id` BIGINT UNSIGNED NOT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_group_name` (`group_name`),
  KEY `idx_student_groups_status` (`status`),
  KEY `idx_student_groups_created_by` (`created_by_admin_id`),
  CONSTRAINT `fk_student_groups_created_by`
    FOREIGN KEY (`created_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. STUDENT GROUP MEMBERS TABLE
CREATE TABLE IF NOT EXISTS `student_group_members` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `group_id` BIGINT UNSIGNED NOT NULL,
  `student_id` BIGINT UNSIGNED NOT NULL,
  `added_by_admin_id` BIGINT UNSIGNED NOT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_group_student_member` (`group_id`, `student_id`),
  KEY `idx_group_members_student` (`student_id`),
  KEY `idx_group_members_group` (`group_id`),
  CONSTRAINT `fk_sgm_group_id`
    FOREIGN KEY (`group_id`) REFERENCES `student_groups` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_sgm_student_id`
    FOREIGN KEY (`student_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_sgm_admin_id`
    FOREIGN KEY (`added_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. TEST ASSIGNMENTS TABLE ENHANCEMENTS
-- Add assignment_source and source_group_id for group tracking
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'test_assignments' AND COLUMN_NAME = 'assignment_source';
SET @stmt = IF(@col_exists = 0, 
    'ALTER TABLE `test_assignments` ADD COLUMN `assignment_source` ENUM(\'INDIVIDUAL\', \'CLASS\', \'GROUP\') NOT NULL DEFAULT \'INDIVIDUAL\' AFTER `student_id`, ADD COLUMN `source_group_id` BIGINT UNSIGNED NULL DEFAULT NULL AFTER `assignment_source`, ADD KEY `idx_assignments_source_group` (`source_group_id`), ADD CONSTRAINT `fk_ta_source_group` FOREIGN KEY (`source_group_id`) REFERENCES `student_groups` (`id`) ON UPDATE CASCADE ON DELETE SET NULL;', 
    'SELECT "Columns assignment_source already exist on test_assignments";');
PREPARE exec_sql FROM @stmt;
EXECUTE exec_sql;
DEALLOCATE PREPARE exec_sql;

-- 7. PROFILE CHANGE REQUESTS TABLE
-- Uses requested_changes JSON column matching the Quizora 2.0 backend API
CREATE TABLE IF NOT EXISTS `profile_change_requests` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `requested_changes` JSON NOT NULL COMMENT 'JSON payload of requested user field changes',
  `reason` VARCHAR(255) NULL DEFAULT NULL,
  `status` ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
  `admin_remarks` VARCHAR(255) NULL DEFAULT NULL,
  `reviewed_by_admin_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `reviewed_at` TIMESTAMP NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_profile_req_user` (`user_id`),
  KEY `idx_profile_req_status` (`status`, `created_at`),
  KEY `idx_profile_req_reviewer` (`reviewed_by_admin_id`),
  CONSTRAINT `fk_pcr_user_id`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_pcr_admin_id`
    FOREIGN KEY (`reviewed_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. CLASS UPGRADE HISTORY / PROMOTION TABLE
CREATE TABLE IF NOT EXISTS `class_upgrade_history` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `student_id` BIGINT UNSIGNED NOT NULL,
  `old_class_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `old_academic_year` VARCHAR(30) NOT NULL,
  `new_class_id` BIGINT UNSIGNED NOT NULL,
  `new_academic_year` VARCHAR(30) NOT NULL,
  `promoted_by_admin_id` BIGINT UNSIGNED NOT NULL,
  `remarks` VARCHAR(255) NULL DEFAULT NULL,
  `promoted_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_cuh_student` (`student_id`),
  KEY `idx_cuh_old_class` (`old_class_id`),
  KEY `idx_cuh_new_class` (`new_class_id`),
  KEY `idx_cuh_promoted_by` (`promoted_by_admin_id`),
  KEY `idx_cuh_promoted_at` (`promoted_at`),
  CONSTRAINT `fk_cuh_student_id`
    FOREIGN KEY (`student_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_cuh_old_class`
    FOREIGN KEY (`old_class_id`) REFERENCES `classes` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT `fk_cuh_new_class`
    FOREIGN KEY (`new_class_id`) REFERENCES `classes` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT `fk_cuh_admin_id`
    FOREIGN KEY (`promoted_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
