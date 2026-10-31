# Quizora 2.0 — Database Deployment & Upgrade Guide

This guide explains how to manage the Quizora 2.0 database on TiDB Cloud Serverless (MySQL 8.0 compatible) and standard MySQL/MariaDB environments.

---

## 1. File Directory Overview

| File Name | Purpose | Target Environment |
| :--- | :--- | :--- |
| `quizora_db_complete.sql` | **Clean Installation:** Contains all 30 production tables in strict topological foreign-key order. | Fresh database setups only. **Never run on existing production!** |
| `schema.sql` | Identical consolidated schema mirror for shared hosting phpMyAdmin. | Fresh installations. |
| `upgrade_migration_v2.sql` | **Non-Destructive Upgrade:** Safely updates schemas for existing databases. | Existing production databases with active data. |
| `verify_database.sql` | **Integrity Audit:** Checks tables, columns, indexes, and constraints. | Any database to verify health. |

---

## 2. Instructions for Existing Production Databases (Render + TiDB Cloud)

**Rule:** NEVER import `quizora_db_complete.sql` into an existing database with registered users or test results.

### Step 1: Open TiDB Cloud Console
1. Log in to [TiDB Cloud](https://tidbcloud.com/).
2. Select your cluster and navigate to **Chat2Query** (or connect via the standard `mysql` CLI).
3. Ensure you are connected to the `quizora_db` database.

### Step 2: Execute Non-Destructive Upgrade Migration
Run the contents of `backend/sql/upgrade_migration_v2.sql`:
- Modifies `user_sessions` columns to support TiDB strict timestamp generation.
- Safely adds `users.pin_hash` if not already present.
- Updates `test_attempts.status` ENUM to include `SUBMITTED`.
- Updates `feedbacks.status` ENUM to include `NEW` and `REVIEWED`.
- Widens `support_complaint_messages.attachment_url` to `VARCHAR(500)`.
- Creates `user_device_tokens` table with 191-character prefix index for push notifications.

### Step 3: Verify Database Schema
Execute `backend/sql/verify_database.sql` to confirm that:
- `user_sessions.last_activity_at` has `DEFAULT CURRENT_TIMESTAMP`.
- All foreign key constraints and indexes are valid.
- Existing table row counts match expected production values.

---

## 3. Instructions for Fresh / Clean Database Setups

For setting up a brand-new staging or test database from scratch:

1. Create an empty database:
   ```sql
   CREATE DATABASE IF NOT EXISTS quizora_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   USE quizora_db;
   ```
2. Import `backend/sql/quizora_db_complete.sql`.
3. Verify that all 30 tables are created without errors.
