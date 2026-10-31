-- ==============================================================================
-- QUIZORA 2.0 — MASTER CONSOLIDATED DATABASE INSTALLATION SCRIPT
-- File: backend/sql/schema.sql
-- Note: backend/sql/quizora_db_complete.sql is the primary master installation script.
-- Application: Quizora 2.0 (Native Android Java/XML + PHP/MySQL Backend)
-- Package ID: com.quizora.app
-- Target Engines: MySQL 5.7+ / MySQL 8.x / MariaDB 10.3+ (InfinityFree / Shared Hosting)
-- Engine: InnoDB | Character Set: utf8mb4 | Collation: utf8mb4_unicode_ci
-- ==============================================================================
-- USAGE INSTRUCTIONS (phpMyAdmin / InfinityFree):
-- 1. Log in to your InfinityFree Control Panel and open phpMyAdmin.
-- 2. In the left sidebar, click directly on your database (e.g. if0_43036101_quizora_db).
-- 3. Confirm that the database is empty before importing this clean-installation file.
-- 4. Click the "Import" tab on the top menu bar.
-- 5. Choose this file (quizora_db_complete.sql) and execute the import.
--
-- SAFETY AND ARCHITECTURAL GUARANTEES:
-- - No DROP DATABASE or DROP TABLE statements.
-- - No hardcoded USE statements (avoids prefix mismatch on shared hosting).
-- - No CREATE DATABASE statements.
-- - No fake users, fake administrators, passwords, or mock production records.
-- - Foreign key constraints are placed in 100% strict topological order.
-- - Universal MariaDB/MySQL 767-byte index safety applied on long VARCHAR keys.
-- - Strictly point-based scoring: zero pass/fail threshold fields.
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 1. CLASSES TABLE
-- Academic classes and departments. Unique constraint ensures no duplicate class tracks.
-- ------------------------------------------------------------------------------
CREATE TABLE `classes` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `class_name` VARCHAR(100) NOT NULL,
  `academic_year` VARCHAR(30) NOT NULL COMMENT 'e.g. 2025-2026',
  `department` VARCHAR(100) NULL DEFAULT NULL COMMENT 'e.g. Computer Science, Information Technology',
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_class_name_year` (`class_name`, `academic_year`),
  KEY `idx_classes_active` (`is_active`),
  KEY `idx_classes_academic_year` (`academic_year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 2. USERS TABLE
-- Core identity store for Students and Administrators.
-- Passwords and Security PINs are stored strictly as BCrypt hashes (cost factor 12).
-- ------------------------------------------------------------------------------
CREATE TABLE `users` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `role` ENUM('STUDENT', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
  `first_name` VARCHAR(50) NOT NULL,
  `middle_name` VARCHAR(50) NULL DEFAULT NULL,
  `last_name` VARCHAR(50) NOT NULL,
  `email` VARCHAR(100) NOT NULL,
  `mobile_number` VARCHAR(15) NOT NULL,
  `location` VARCHAR(100) NOT NULL COMMENT 'City, State, or Campus location',
  `class_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT 'Foreign key to classes; NULL for admins',
  `password_hash` VARCHAR(255) NOT NULL COMMENT 'BCrypt hash (cost 12)',
  `pin_hash` VARCHAR(255) NULL DEFAULT NULL COMMENT 'BCrypt hash of 4-digit security PIN',
  `is_email_verified` TINYINT(1) NOT NULL DEFAULT 0,
  `approval_status` ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
  `approved_by_admin_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `approved_at` TIMESTAMP NULL DEFAULT NULL,
  `rejection_reason` VARCHAR(255) NULL DEFAULT NULL,
  `status` ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_email` (`email`),
  UNIQUE KEY `uk_users_mobile` (`mobile_number`),
  KEY `idx_users_role_status` (`role`, `status`),
  KEY `idx_users_approval_status` (`approval_status`),
  KEY `idx_users_class_id` (`class_id`),
  KEY `idx_users_approved_by` (`approved_by_admin_id`),
  CONSTRAINT `fk_users_class_id`
    FOREIGN KEY (`class_id`) REFERENCES `classes` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT `fk_users_approved_by`
    FOREIGN KEY (`approved_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 3. EMAIL OTPS TABLE
-- Time-limited 6-digit OTP codes for Registration, Password Reset, and PIN Reset.
-- ------------------------------------------------------------------------------
CREATE TABLE `email_otps` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `email` VARCHAR(100) NOT NULL,
  `otp_hash` VARCHAR(255) NOT NULL COMMENT 'BCrypt hash of 6-digit OTP',
  `purpose` ENUM('REGISTRATION', 'PASSWORD_RESET', 'PIN_RESET', 'PIN_CHANGE') NOT NULL DEFAULT 'REGISTRATION',
  `expires_at` TIMESTAMP NOT NULL,
  `is_used` TINYINT(1) NOT NULL DEFAULT 0,
  `attempt_count` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Max 5 attempts allowed before invalidation',
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_otps_email_purpose` (`email`, `purpose`, `is_used`, `expires_at`),
  KEY `idx_otps_expires` (`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 4. USER SESSIONS TABLE
-- Stateful single-device sessions. Only one active session permitted per user.
-- Plaintext tokens are NEVER stored; session_token_hash holds SHA-256 binary hash.
-- ------------------------------------------------------------------------------
CREATE TABLE `user_sessions` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `session_token_hash` CHAR(64) NOT NULL COMMENT 'SHA-256 hash of Bearer token',
  `device_info` VARCHAR(255) NULL DEFAULT NULL,
  `ip_address` VARCHAR(45) NULL DEFAULT NULL,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `last_activity_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `revoked_at` TIMESTAMP NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_session_token_hash` (`session_token_hash`),
  KEY `idx_sessions_user_active` (`user_id`, `is_active`),
  KEY `idx_sessions_last_activity` (`last_activity_at`),
  CONSTRAINT `fk_sessions_user_id`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 5. TESTS TABLE
-- Assessment metadata, schedule windows, and result publication rules.
-- Strictly point-based scoring: zero pass/fail threshold fields.
-- ------------------------------------------------------------------------------
CREATE TABLE `tests` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(150) NOT NULL,
  `description` TEXT NULL DEFAULT NULL,
  `subject` VARCHAR(100) NOT NULL,
  `duration_minutes` INT UNSIGNED NOT NULL COMMENT 'Assessment duration in minutes',
  `total_marks` DECIMAL(6,2) NOT NULL DEFAULT 0.00,
  `negative_mark_per_question` DECIMAL(4,2) NOT NULL DEFAULT 0.00 COMMENT 'Marks deducted for incorrect answer (e.g. 0.25)',
  `schedule_mode` ENUM('FIXED', 'FLEXIBLE') NOT NULL DEFAULT 'FLEXIBLE' COMMENT 'FIXED = exact start/end; FLEXIBLE = open window',
  `start_time` TIMESTAMP NOT NULL COMMENT 'Assessment window open time (server authoritative)',
  `end_time` TIMESTAMP NOT NULL COMMENT 'Assessment window close time (server authoritative)',
  `result_mode` ENUM('INSTANT', 'MANUAL') NOT NULL DEFAULT 'MANUAL' COMMENT 'INSTANT = publish on submit; MANUAL = admin publish',
  `is_result_published` TINYINT(1) NOT NULL DEFAULT 0,
  `status` ENUM('DRAFT', 'PUBLISHED', 'COMPLETED', 'ARCHIVED') NOT NULL DEFAULT 'DRAFT',
  `created_by_admin_id` BIGINT UNSIGNED NOT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_tests_status_dates` (`status`, `start_time`, `end_time`),
  KEY `idx_tests_created_by` (`created_by_admin_id`),
  KEY `idx_tests_published_res` (`is_result_published`),
  KEY `idx_tests_result_mode` (`result_mode`),
  CONSTRAINT `fk_tests_created_by`
    FOREIGN KEY (`created_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 6. QUESTIONS TABLE
-- Question bank supporting SINGLE_MCQ, MULTI_MCQ, and TRUE_FALSE question types.
-- ------------------------------------------------------------------------------
CREATE TABLE `questions` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `question_text` TEXT NOT NULL,
  `question_type` ENUM('SINGLE_MCQ', 'MULTI_MCQ', 'TRUE_FALSE') NOT NULL DEFAULT 'SINGLE_MCQ',
  `subject` VARCHAR(100) NOT NULL,
  `topic` VARCHAR(100) NULL DEFAULT NULL,
  `difficulty` ENUM('EASY', 'MEDIUM', 'HARD') NOT NULL DEFAULT 'MEDIUM',
  `default_marks` DECIMAL(5,2) NOT NULL DEFAULT 1.00,
  `explanation` TEXT NULL DEFAULT NULL COMMENT 'Detailed explanation revealed only after result publication',
  `created_by_admin_id` BIGINT UNSIGNED NOT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_questions_subject_type` (`subject`, `question_type`),
  KEY `idx_questions_difficulty` (`difficulty`),
  KEY `idx_questions_created_by` (`created_by_admin_id`),
  CONSTRAINT `fk_questions_created_by`
    FOREIGN KEY (`created_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 7. QUESTION OPTIONS TABLE
-- Answer choices for questions. is_correct is strictly concealed during active test.
-- ------------------------------------------------------------------------------
CREATE TABLE `question_options` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `question_id` BIGINT UNSIGNED NOT NULL,
  `option_text` TEXT NOT NULL,
  `is_correct` TINYINT(1) NOT NULL DEFAULT 0,
  `option_order` TINYINT UNSIGNED NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  KEY `idx_options_question_id` (`question_id`),
  KEY `idx_options_order` (`question_id`, `option_order`),
  CONSTRAINT `fk_options_question_id`
    FOREIGN KEY (`question_id`) REFERENCES `questions` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 8. TEST QUESTIONS LINKING TABLE
-- Associates questions with tests in defined sequence with per-test marks.
-- ------------------------------------------------------------------------------
CREATE TABLE `test_questions` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `test_id` BIGINT UNSIGNED NOT NULL,
  `question_id` BIGINT UNSIGNED NOT NULL,
  `question_order` INT UNSIGNED NOT NULL DEFAULT 1,
  `marks` DECIMAL(5,2) NOT NULL DEFAULT 1.00,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_test_question` (`test_id`, `question_id`),
  KEY `idx_tq_test_order` (`test_id`, `question_order`),
  KEY `idx_tq_question_id` (`question_id`),
  CONSTRAINT `fk_tq_test_id`
    FOREIGN KEY (`test_id`) REFERENCES `tests` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_tq_question_id`
    FOREIGN KEY (`question_id`) REFERENCES `questions` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 9. STUDENT GROUPS TABLE
-- Cross-class student groupings for targeted test assignments and announcements.
-- ------------------------------------------------------------------------------
CREATE TABLE `student_groups` (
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

-- ------------------------------------------------------------------------------
-- 10. STUDENT GROUP MEMBERS TABLE
-- Many-to-many relationship between student groups and approved active students.
-- ------------------------------------------------------------------------------
CREATE TABLE `student_group_members` (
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

-- ------------------------------------------------------------------------------
-- 11. TEST ASSIGNMENTS TABLE
-- Tracks which students are eligible to sit for which assessment.
-- Assignment source tracks whether assigned individually, by class, or by group.
-- ------------------------------------------------------------------------------
CREATE TABLE `test_assignments` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `test_id` BIGINT UNSIGNED NOT NULL,
  `student_id` BIGINT UNSIGNED NOT NULL,
  `assignment_source` ENUM('INDIVIDUAL', 'CLASS', 'GROUP') NOT NULL DEFAULT 'INDIVIDUAL',
  `source_group_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `assigned_by_admin_id` BIGINT UNSIGNED NOT NULL,
  `assigned_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_test_student_assign` (`test_id`, `student_id`),
  KEY `idx_assignments_student` (`student_id`),
  KEY `idx_assignments_test` (`test_id`),
  KEY `idx_assignments_source_group` (`source_group_id`),
  CONSTRAINT `fk_ta_test_id`
    FOREIGN KEY (`test_id`) REFERENCES `tests` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_ta_student_id`
    FOREIGN KEY (`student_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_ta_source_group`
    FOREIGN KEY (`source_group_id`) REFERENCES `student_groups` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT `fk_ta_admin_id`
    FOREIGN KEY (`assigned_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 12. TEST ATTEMPTS TABLE
-- Tracks test attempt lifecycle (IN_PROGRESS, COMPLETED, TIMED_OUT).
-- Enforces single attempt per student and authoritative server grading.
-- ------------------------------------------------------------------------------
CREATE TABLE `test_attempts` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `test_id` BIGINT UNSIGNED NOT NULL,
  `student_id` BIGINT UNSIGNED NOT NULL,
  `server_start_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Authoritative start time set by server',
  `server_deadline` TIMESTAMP NOT NULL COMMENT 'Authoritative deadline set by server; device clock cannot alter',
  `submission_time` TIMESTAMP NULL DEFAULT NULL COMMENT 'When attempt was finalized',
  `time_taken_seconds` INT UNSIGNED NULL DEFAULT 0,
  `total_questions` INT UNSIGNED NOT NULL DEFAULT 0,
  `answered_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `unanswered_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `correct_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `wrong_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `score` DECIMAL(6,2) NOT NULL DEFAULT 0.00 COMMENT 'Authoritative score calculated on server',
  `total_marks` DECIMAL(6,2) NOT NULL DEFAULT 0.00,
  `percentage` DECIMAL(5,2) NOT NULL DEFAULT 0.00,
  `status` ENUM('IN_PROGRESS', 'SUBMITTED', 'COMPLETED', 'TIMED_OUT') NOT NULL DEFAULT 'IN_PROGRESS',
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_test_student_attempt` (`test_id`, `student_id`),
  KEY `idx_attempts_student_status` (`student_id`, `status`),
  KEY `idx_attempts_test_score` (`test_id`, `score`),
  KEY `idx_attempts_status_deadline` (`status`, `server_deadline`),
  CONSTRAINT `fk_attempts_test_id`
    FOREIGN KEY (`test_id`) REFERENCES `tests` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_attempts_student_id`
    FOREIGN KEY (`student_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 13. ATTEMPT ANSWERS TABLE
-- Records student answers in real-time autosave.
-- ------------------------------------------------------------------------------
CREATE TABLE `attempt_answers` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `attempt_id` BIGINT UNSIGNED NOT NULL,
  `question_id` BIGINT UNSIGNED NOT NULL,
  `selected_option_ids` JSON NULL DEFAULT NULL COMMENT 'JSON array of selected option IDs, e.g. [12, 14]',
  `is_answered` TINYINT(1) NOT NULL DEFAULT 0,
  `is_marked_for_review` TINYINT(1) NOT NULL DEFAULT 0,
  `is_correct` TINYINT(1) NULL DEFAULT NULL COMMENT 'Computed by ScoringEngine upon submit',
  `marks_awarded` DECIMAL(5,2) NOT NULL DEFAULT 0.00 COMMENT 'Positive marks or negative penalty',
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_attempt_question` (`attempt_id`, `question_id`),
  KEY `idx_aa_attempt` (`attempt_id`),
  KEY `idx_aa_question` (`question_id`),
  CONSTRAINT `fk_aa_attempt_id`
    FOREIGN KEY (`attempt_id`) REFERENCES `test_attempts` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_aa_question_id`
    FOREIGN KEY (`question_id`) REFERENCES `questions` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 14. NOTIFICATIONS TABLE
-- Broadcast and targeted announcements dispatched by administrators.
-- ------------------------------------------------------------------------------
CREATE TABLE `notifications` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(150) NOT NULL,
  `message` TEXT NOT NULL,
  `category` ENUM('TEST', 'RESULT', 'SYSTEM', 'GENERAL', 'ACCOUNT') NOT NULL DEFAULT 'GENERAL',
  `target_role` ENUM('ALL', 'STUDENT', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
  `created_by_admin_id` BIGINT UNSIGNED NOT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_notif_target_created` (`target_role`, `created_at`),
  KEY `idx_notif_created_by` (`created_by_admin_id`),
  CONSTRAINT `fk_notif_admin_id`
    FOREIGN KEY (`created_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 15. USER NOTIFICATIONS TABLE
-- Maps notifications to individual users with read/unread tracking.
-- ------------------------------------------------------------------------------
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
  KEY `idx_user_notif_created` (`user_id`, `created_at`),
  CONSTRAINT `fk_un_user_id`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_un_notif_id`
    FOREIGN KEY (`notification_id`) REFERENCES `notifications` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 16. FEEDBACKS TABLE
-- Student feedback submissions and administrator resolutions.
-- ------------------------------------------------------------------------------
CREATE TABLE `feedbacks` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `student_id` BIGINT UNSIGNED NOT NULL,
  `category` VARCHAR(50) NOT NULL COMMENT 'e.g. APP_EXPERIENCE, QUESTION_ERROR, TECHNICAL',
  `rating` TINYINT UNSIGNED NOT NULL DEFAULT 5 COMMENT 'Star rating 1 to 5',
  `message` TEXT NOT NULL,
  `status` ENUM('NEW', 'PENDING', 'REVIEWED', 'RESOLVED') NOT NULL DEFAULT 'PENDING',
  `admin_reply` TEXT NULL DEFAULT NULL,
  `resolved_by_admin_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `resolved_at` TIMESTAMP NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_feedbacks_student` (`student_id`),
  KEY `idx_feedbacks_status` (`status`),
  KEY `idx_feedbacks_resolved_by` (`resolved_by_admin_id`),
  CONSTRAINT `fk_feedbacks_student_id`
    FOREIGN KEY (`student_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_feedbacks_admin_id`
    FOREIGN KEY (`resolved_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 17. PROFILE CHANGE REQUESTS TABLE
-- Governs student profile updates. Direct edits are blocked with HTTP 403;
-- proposals are queued as PENDING and applied to users upon admin review.
-- ------------------------------------------------------------------------------
CREATE TABLE `profile_change_requests` (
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

-- ------------------------------------------------------------------------------
-- 18. CLASS UPGRADE HISTORY / PROMOTION TABLE
-- Records student academic promotions across classes and academic years.
-- Promotion updates users.class_id, but NEVER deletes historical attempts.
-- ------------------------------------------------------------------------------
CREATE TABLE `class_upgrade_history` (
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

-- ------------------------------------------------------------------------------
-- 19. APP VERSIONS TABLE
-- Minimum supported version check and remote force update configuration.
-- ------------------------------------------------------------------------------
CREATE TABLE `app_versions` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `platform` VARCHAR(20) NOT NULL DEFAULT 'ANDROID',
  `current_version` VARCHAR(20) NOT NULL,
  `minimum_supported_version` VARCHAR(20) NOT NULL,
  `is_force_update_required` TINYINT(1) NOT NULL DEFAULT 0,
  `update_url` VARCHAR(255) NOT NULL,
  `release_notes` TEXT NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_platform` (`platform`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 20. ACTIVITY LOGS TABLE
-- Audit log of critical system operations.
-- Passwords, PINs, tokens, and raw OTPs are strictly excluded.
-- ------------------------------------------------------------------------------
CREATE TABLE `activity_logs` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `action` VARCHAR(60) NOT NULL COMMENT 'e.g. USER_LOGIN, TEST_PUBLISHED, STUDENT_PROMOTED, RESULT_PUBLISHED',
  `entity_type` VARCHAR(40) NULL DEFAULT NULL COMMENT 'e.g. USER, TEST, QUESTION, ATTEMPT, GROUP, CLASS',
  `entity_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `details` JSON NULL DEFAULT NULL COMMENT 'Non-sensitive contextual metadata',
  `ip_address` VARCHAR(45) NULL DEFAULT NULL,
  `user_agent` VARCHAR(255) NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_activity_user_action` (`user_id`, `action`),
  KEY `idx_activity_created_at` (`created_at`),
  KEY `idx_activity_entity` (`entity_type`, `entity_id`),
  CONSTRAINT `fk_activity_user_id`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 21. SUPPORT COMPLAINTS TABLE
-- Formal student grievance and support ticket tracking.
-- ------------------------------------------------------------------------------
CREATE TABLE `support_complaints` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `complaint_code` VARCHAR(32) NOT NULL,
  `student_id` BIGINT UNSIGNED NOT NULL,
  `category` VARCHAR(50) NOT NULL,
  `title` VARCHAR(150) NOT NULL,
  `description` TEXT NOT NULL,
  `related_test_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `related_article_key` VARCHAR(100) NULL DEFAULT NULL,
  `status` ENUM('OPEN', 'PENDING', 'IN_REVIEW', 'RESOLVED', 'CLOSED') NOT NULL DEFAULT 'OPEN',
  `resolution_notes` TEXT NULL DEFAULT NULL,
  `resolved_by_admin_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `resolved_at` TIMESTAMP NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_complaint_code` (`complaint_code`),
  KEY `idx_complaints_student_status` (`student_id`, `status`),
  KEY `idx_complaints_category` (`category`),
  KEY `idx_complaints_related_test` (`related_test_id`),
  KEY `idx_complaints_resolved_by` (`resolved_by_admin_id`),
  CONSTRAINT `fk_sc_student_id`
    FOREIGN KEY (`student_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_sc_test_id`
    FOREIGN KEY (`related_test_id`) REFERENCES `tests` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT `fk_sc_resolved_by`
    FOREIGN KEY (`resolved_by_admin_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 22. SUPPORT COMPLAINT MESSAGES TABLE
-- Conversation thread for complaint tickets.
-- Supports up to 3 attachments stored as comma-separated URLs in attachment_url (VARCHAR 500).
-- ------------------------------------------------------------------------------
CREATE TABLE `support_complaint_messages` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `complaint_id` BIGINT UNSIGNED NOT NULL,
  `sender_id` BIGINT UNSIGNED NOT NULL,
  `sender_role` ENUM('STUDENT', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
  `message` TEXT NOT NULL,
  `attachment_url` VARCHAR(500) NULL DEFAULT NULL COMMENT 'Comma-separated relative URLs for up to 3 attachments',
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_scm_complaint` (`complaint_id`, `created_at`),
  KEY `idx_scm_sender` (`sender_id`),
  CONSTRAINT `fk_scm_complaint_id`
    FOREIGN KEY (`complaint_id`) REFERENCES `support_complaints` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_scm_sender_id`
    FOREIGN KEY (`sender_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 23. HELP CATEGORIES TABLE
-- Master categories for Help & Support topics.
-- ------------------------------------------------------------------------------
CREATE TABLE `help_categories` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `category_key` VARCHAR(50) NOT NULL,
  `icon_name` VARCHAR(50) NOT NULL DEFAULT 'ic_help',
  `display_order` INT NOT NULL DEFAULT 0,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_key` (`category_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 24. HELP ARTICLES TABLE
-- Master problem catalog for self-help troubleshooting.
-- ------------------------------------------------------------------------------
CREATE TABLE `help_articles` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `category_key` VARCHAR(50) NOT NULL,
  `problem_key` VARCHAR(100) NOT NULL,
  `display_order` INT NOT NULL DEFAULT 0,
  `is_published` TINYINT(1) NOT NULL DEFAULT 1,
  `screenshot_path` VARCHAR(255) NULL DEFAULT NULL,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_problem_key` (`problem_key`),
  KEY `idx_articles_cat` (`category_key`, `is_published`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 25. HELP ARTICLE TRANSLATIONS TABLE
-- Multilingual troubleshooting guides (English, Hindi, Marathi).
-- ------------------------------------------------------------------------------
CREATE TABLE `help_article_translations` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `article_id` INT UNSIGNED NOT NULL,
  `language_code` VARCHAR(5) NOT NULL DEFAULT 'en',
  `title` VARCHAR(255) NOT NULL,
  `summary` TEXT NOT NULL,
  `steps_json` JSON NOT NULL,
  `aliases_json` JSON NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_art_lang` (`article_id`, `language_code`),
  CONSTRAINT `fk_hat_article_id`
    FOREIGN KEY (`article_id`) REFERENCES `help_articles` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 26. HELP FAQS TABLE
-- Master FAQ repository for student queries.
-- ------------------------------------------------------------------------------
CREATE TABLE `help_faqs` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `category_key` VARCHAR(50) NOT NULL DEFAULT 'general',
  `display_order` INT NOT NULL DEFAULT 0,
  `is_published` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_faqs_published` (`is_published`, `display_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 27. HELP FAQ TRANSLATIONS TABLE
-- Localized FAQ questions and answers.
-- ------------------------------------------------------------------------------
CREATE TABLE `help_faq_translations` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `faq_id` INT UNSIGNED NOT NULL,
  `language_code` VARCHAR(5) NOT NULL DEFAULT 'en',
  `question` VARCHAR(255) NOT NULL,
  `answer` TEXT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_faq_lang` (`faq_id`, `language_code`),
  CONSTRAINT `fk_hft_faq_id`
    FOREIGN KEY (`faq_id`) REFERENCES `help_faqs` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 28. HELP CONVERSATIONS TABLE
-- Runtime session tracking for support chatbot conversations.
-- ------------------------------------------------------------------------------
CREATE TABLE `help_conversations` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `student_id` BIGINT UNSIGNED NOT NULL,
  `session_id` VARCHAR(64) NOT NULL,
  `language_code` VARCHAR(5) NOT NULL DEFAULT 'en',
  `current_category_key` VARCHAR(50) NULL DEFAULT NULL,
  `current_problem_key` VARCHAR(100) NULL DEFAULT NULL,
  `current_step_index` INT NOT NULL DEFAULT 0,
  `status` ENUM('ACTIVE', 'RESOLVED', 'ESCALATED') NOT NULL DEFAULT 'ACTIVE',
  `resolution_outcome` VARCHAR(50) NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_hc_student` (`student_id`, `status`),
  KEY `idx_hc_session` (`session_id`),
  CONSTRAINT `fk_hc_student_id`
    FOREIGN KEY (`student_id`) REFERENCES `users` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 29. HELP CONVERSATION MESSAGES TABLE
-- Message history for interactive troubleshooting chatbot sessions.
-- ------------------------------------------------------------------------------
CREATE TABLE `help_conversation_messages` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `conversation_id` BIGINT UNSIGNED NOT NULL,
  `sender` ENUM('BOT', 'USER') NOT NULL,
  `message_type` ENUM('TEXT', 'OPTIONS', 'STEPS', 'DECISION', 'COMPLAINT_ACTION') NOT NULL DEFAULT 'TEXT',
  `content` TEXT NOT NULL,
  `payload_json` JSON NULL DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_hcm_conv` (`conversation_id`, `created_at`),
  CONSTRAINT `fk_hcm_conv_id`
    FOREIGN KEY (`conversation_id`) REFERENCES `help_conversations` (`id`)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 30. USER DEVICE TOKENS TABLE
-- Firebase Cloud Messaging (FCM) registration tokens for push notifications.
-- Uses 191-byte prefix on fcm_token index for universal MySQL/MariaDB utf8mb4 safety.
-- ------------------------------------------------------------------------------
CREATE TABLE `user_device_tokens` (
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
