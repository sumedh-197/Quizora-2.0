-- ==============================================================================
-- QUIZORA 2.0 — COMPLAINT STATUS NORMALIZATION & ATTACHMENT MIGRATION
-- Engine: InnoDB | Charset: utf8mb4 | Collation: utf8mb4_unicode_ci
-- ==============================================================================

USE `quizora_db`;

-- 1. Update status enum on support_complaints to prioritize OPEN, RESOLVED, CLOSED
ALTER TABLE `support_complaints` 
  MODIFY COLUMN `status` ENUM('OPEN', 'PENDING', 'IN_REVIEW', 'RESOLVED', 'CLOSED') NOT NULL DEFAULT 'OPEN';

-- 2. Safely map legacy PENDING and IN_REVIEW records to OPEN
UPDATE `support_complaints` 
  SET `status` = 'OPEN' 
  WHERE `status` IN ('PENDING', 'IN_REVIEW');

-- 3. Ensure attachment_url column exists in support_complaint_messages
ALTER TABLE `support_complaint_messages`
  MODIFY COLUMN `attachment_url` VARCHAR(500) NULL DEFAULT NULL;
