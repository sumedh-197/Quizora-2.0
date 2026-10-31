-- ==============================================================================
-- QUIZORA 2.0 — DATABASE INTEGRITY VERIFICATION SCRIPT
-- File: backend/sql/verify_database.sql
-- Target: TiDB Cloud Serverless / MySQL 8.x / MariaDB 10.3+
-- Purpose: Audits table presence, core columns, constraints, and record counts.
-- ==============================================================================

-- 1. Table Existence Check (Expect 30 Core Tables)
SELECT 
    table_name,
    table_rows,
    create_time
FROM information_schema.tables 
WHERE table_schema = DATABASE()
ORDER BY table_name ASC;

-- 2. Audit user_sessions Schema for TiDB Strict Mode Compatibility
SELECT 
    column_name, 
    column_type, 
    is_nullable, 
    column_default, 
    extra 
FROM information_schema.columns 
WHERE table_schema = DATABASE() AND table_name = 'user_sessions'
ORDER BY ordinal_position ASC;

-- 3. Audit users Schema for pin_hash and Auth Columns
SELECT 
    column_name, 
    column_type, 
    is_nullable, 
    column_default 
FROM information_schema.columns 
WHERE table_schema = DATABASE() AND table_name = 'users' 
  AND column_name IN ('id', 'email', 'password_hash', 'pin_hash', 'role', 'status', 'approval_status', 'is_email_verified')
ORDER BY ordinal_position ASC;

-- 4. Audit Foreign Keys Integrity
SELECT 
    table_name, 
    column_name, 
    constraint_name, 
    referenced_table_name, 
    referenced_column_name 
FROM information_schema.key_column_usage 
WHERE table_schema = DATABASE() AND referenced_table_name IS NOT NULL
ORDER BY table_name, column_name;

-- 5. Summary Record Counts
SELECT 'classes' AS entity, COUNT(*) AS count FROM `classes`
UNION ALL
SELECT 'users' AS entity, COUNT(*) AS count FROM `users`
UNION ALL
SELECT 'user_sessions' AS entity, COUNT(*) AS count FROM `user_sessions`
UNION ALL
SELECT 'email_otps' AS entity, COUNT(*) AS count FROM `email_otps`
UNION ALL
SELECT 'tests' AS entity, COUNT(*) AS count FROM `tests`
UNION ALL
SELECT 'questions' AS entity, COUNT(*) AS count FROM `questions`;
