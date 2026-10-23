-- ==============================================================================
-- QUIZORA 2.0 — FIREBASE CLOUD MESSAGING (FCM) DEVICE TOKENS MIGRATION
-- Engine: InnoDB | Charset: utf8mb4 | Collation: utf8mb4_unicode_ci
-- Safe for direct execution across any MySQL/MariaDB environment.
-- ==============================================================================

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

-- Widen token column if previously created as VARCHAR(255)
-- Safe to run; ignores if already correct
-- ALTER TABLE `user_device_tokens` MODIFY COLUMN `fcm_token` VARCHAR(500) NOT NULL;
