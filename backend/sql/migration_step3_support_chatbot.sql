-- ==============================================================================
-- QUIZORA 2.0 — SUPPORT ECOSYSTEM & DETERMINISTIC CHATBOT MIGRATION
-- Engine: InnoDB | Charset: utf8mb4 | Collation: utf8mb4_unicode_ci
-- ==============================================================================

-- NOTE FOR phpMyAdmin / InfinityFree:
-- Do NOT execute 'USE quizora_db;'. Instead, click on your assigned database 
-- (e.g. if0_43036101_quizora_db) in the phpMyAdmin left sidebar before running.
-- USE `quizora_db`;

-- 1. SUPPORT COMPLAINTS TABLE
CREATE TABLE IF NOT EXISTS `support_complaints` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `complaint_code` VARCHAR(30) NOT NULL COMMENT 'e.g. CMP-2026-0001',
  `student_id` BIGINT UNSIGNED NOT NULL,
  `category` ENUM('LOGIN_OTP', 'ASSESSMENT', 'RESULTS', 'ACCOUNT_PROFILE', 'TECHNICAL', 'OTHER') NOT NULL DEFAULT 'OTHER',
  `title` VARCHAR(200) NOT NULL,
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
  KEY `idx_complaints_student` (`student_id`, `created_at`),
  KEY `idx_complaints_status` (`status`, `created_at`),
  KEY `idx_complaints_category` (`category`),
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

-- 2. SUPPORT COMPLAINT MESSAGES (CONVERSATION THREAD)
CREATE TABLE IF NOT EXISTS `support_complaint_messages` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `complaint_id` BIGINT UNSIGNED NOT NULL,
  `sender_id` BIGINT UNSIGNED NOT NULL,
  `sender_role` ENUM('STUDENT', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
  `message` TEXT NOT NULL,
  `attachment_url` VARCHAR(255) NULL DEFAULT NULL,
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

-- 3. HELP CATEGORIES TABLE
CREATE TABLE IF NOT EXISTS `help_categories` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `category_key` VARCHAR(50) NOT NULL,
  `icon_name` VARCHAR(50) NOT NULL DEFAULT 'ic_help',
  `display_order` INT NOT NULL DEFAULT 0,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_key` (`category_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. HELP ARTICLES TABLE (MASTER CATALOG)
CREATE TABLE IF NOT EXISTS `help_articles` (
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

-- 5. HELP ARTICLE TRANSLATIONS (EN, HI, MR)
CREATE TABLE IF NOT EXISTS `help_article_translations` (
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

-- 6. HELP FAQS TABLE
CREATE TABLE IF NOT EXISTS `help_faqs` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `category_key` VARCHAR(50) NOT NULL DEFAULT 'general',
  `display_order` INT NOT NULL DEFAULT 0,
  `is_published` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_faqs_published` (`is_published`, `display_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. HELP FAQ TRANSLATIONS (EN, HI, MR)
CREATE TABLE IF NOT EXISTS `help_faq_translations` (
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

-- 8. HELP CONVERSATIONS (CHATBOT RUNTIME SESSIONS)
CREATE TABLE IF NOT EXISTS `help_conversations` (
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

-- 9. HELP CONVERSATION MESSAGES
CREATE TABLE IF NOT EXISTS `help_conversation_messages` (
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
