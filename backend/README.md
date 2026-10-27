# Quizora 2.0 — Production PHP 8.x REST API Backend

A production-grade, server-authoritative REST API backend built in **PHP 8.x** with **MySQL 8.x (InnoDB, utf8mb4)** for the **Quizora 2.0** Native Android assessment management platform.

---

## 1. System Overview & Architecture

- **Primary Source of Truth**: MySQL 8.x holds all canonical data. Android clients communicate **only** via HTTPS JSON REST endpoints.
- **Strict Role Separation**:
  - `STUDENT`: Self-registration with email OTP verification, administrative approval gating, single-device active session, test taking with synchronized timer, and result viewing (when released).
  - `ADMIN`: Batch/class management, student approvals & account suspensions, comprehensive test authoring (`FIXED` & `FLEXIBLE` schedule modes), question repository management (`SINGLE_MCQ`, `MULTI_MCQ`, `TRUE_FALSE`), assignment control, result publishing, notification broadcasting, and student feedback triage.
  - **No Teacher Role**: Strictly excluded from database, middleware, and API design.
- **Zero Pass/Fail**: Pass marks and pass/fail indicators are strictly omitted. Only earned raw scores, total marks, percentage, and accuracy metrics are computed and persisted.
- **Server-Authoritative Evaluation**:
  - Scores, correct/wrong counts, and time taken are strictly computed by the server upon submission.
  - Question correct options are **never** leaked to client devices before result publication.
  - Test attempts enforce a single attempt per student per test (`UNIQUE (test_id, student_id)`).

---

## 2. Directory Structure

```
backend/
├── config/
│   ├── database.php          # PDO connection with persistent configuration and error modes
│   ├── constants.php         # Application constants (roles, question types, statuses)
│   └── mailer.php            # SMTP and mail dispatch service for OTPs and notifications
├── middleware/
│   ├── auth_middleware.php   # Bearer token validation and active session verification
│   └── role_middleware.php   # Role authorization guards (requireAdmin, requireStudent)
├── helpers/
│   ├── response.php          # Standardized JSON response formatting & error handler
│   ├── validator.php         # Strict request payload input validation
│   ├── scoring.php           # Authoritative server-side evaluation & grading engine
│   └── activity_logger.php   # Audit logging (excluding credentials, OTPs, or tokens)
├── api/
│   ├── auth/                 # register.php, verify_otp.php, resend_otp.php, login.php, logout.php, verify_session.php
│   ├── student/              # dashboard.php, tests.php, test_details.php, history.php, profile.php, update_profile.php, feedback.php, notifications.php, mark_notification_read.php
│   ├── attempts/             # start.php, save_answer.php, submit.php
│   ├── results/              # view.php
│   ├── admin/                # dashboard.php, students.php, approve_student.php, reject_student.php, update_student_status.php, classes.php, feedback.php, feedback/resolve.php, notifications/broadcast.php
│   │   └── tests/            # list.php, create.php, update.php, publish.php, delete.php, assign.php, assignments.php, attempts.php, publish_results.php
│   │       └── questions/    # list.php, add.php, update.php, delete.php
│   └── app/                  # version.php
└── sql/
    ├── quizora_db_complete.sql   # Master clean-installation schema (30 tables)
    ├── schema.sql                # Complete schema definition reference
    ├── migration_step2.sql       # Historical migration (PIN, groups, promotions)
    ├── migration_step3_support_chatbot.sql # Historical migration (Support, KB, Chatbot)
    ├── migration_step4_complaint_status_and_uploads.sql # Historical migration (Status & Attachments)
    └── migration_step5_fcm_device_tokens.sql # Historical migration (FCM tokens)
```

---

## 3. Database Configuration & Setup

### Requirements
- **PHP**: 8.1+ (with `pdo_mysql`, `openssl`, `mbstring`, `json`)
- **MySQL**: 8.0+ / MariaDB 10.3+
- **Web Server**: Apache (`mod_rewrite` enabled) or NGINX

### Database Setup
1. For a clean installation, import `backend/sql/quizora_db_complete.sql` into your empty database via phpMyAdmin:
   ```bash
   mysql -u <username> -p <database_name> < backend/sql/quizora_db_complete.sql
   ```
2. Configure credentials in `/backend/config/database.php` or provide Environment Variables:
   - `DB_HOST`: Hostname (default: `localhost` or `127.0.0.1`)
   - `DB_PORT`: Port (default: `3306`)
   - `DB_NAME`: Database name (default: `quizora_db`)
   - `DB_USER`: Database user
   - `DB_PASS`: Database password
   - `DB_CHARSET`: `utf8mb4`

---

## 4. SMTP / Mailer Configuration

Configure SMTP environment variables or update `/backend/config/mailer.php`:
- `SMTP_HOST`: e.g., `smtp.mailgun.org` / `smtp.gmail.com`
- `SMTP_PORT`: `587` (TLS) or `465` (SSL)
- `SMTP_USER`: SMTP account username
- `SMTP_PASS`: SMTP account password
- `SMTP_FROM_EMAIL`: `noreply@quizora.com`
- `SMTP_FROM_NAME`: `Quizora Assessment Portal`

---

## 5. Security & Session Architecture

1. **Bearer Token Authentication**:
   - Authentication tokens are generated using cryptographically secure random bytes: `bin2hex(random_bytes(32))`.
   - The server stores only the **SHA-256 hash** of the token in the `user_sessions` table (`session_token_hash`).
   - Clients send the unhashed bearer token in the HTTP header:
     ```http
     Authorization: Bearer <token>
     ```
2. **Single-Device Session Enforcement**:
   - Upon successful login, the server automatically invalidates (sets `is_active = 0`, records `revoked_at = NOW()`) all prior active sessions for that user.
   - Any previous device attempting to access protected endpoints receives a `401 Unauthorized` (`SESSION_INACTIVE` or `SESSION_REVOKED`).
3. **Password Security**:
   - Stored using `password_hash()` with `PASSWORD_BCRYPT` (cost: 12) or `PASSWORD_ARGON2ID`. Plaintext passwords are never logged or stored.
4. **OTP Security**:
   - OTP codes are 6-digit cryptographically secure integers generated via `random_int(100000, 999999)`.
   - Only `password_hash()` representations of OTPs are persisted in `email_otps`.
   - Expires after 10 minutes (`OTP_EXPIRY_MINUTES = 10`), limited to 5 verification attempts (`MAX_OTP_ATTEMPTS = 5`), with resend throttle cooldown.
5. **Role-Based Guards**:
   - Endpoints in `/api/admin/*` require `RoleMiddleware::requireAdmin()`.
   - Endpoints in `/api/student/*` and `/api/attempts/*` require `RoleMiddleware::requireStudent()` and verify that the student is `APPROVED` and `ACTIVE`.

---

## 6. Standard API Response Structure

All endpoints return a uniform JSON format:

### Success Response
```json
{
  "success": true,
  "message": "Operation completed successfully.",
  "data": { ... },
  "error_code": null,
  "timestamp": 1726830000
}
```

### Error Response
```json
{
  "success": false,
  "message": "Human-readable explanation of error.",
  "data": null,
  "error_code": "ERROR_CODE_STRING",
  "timestamp": 1726830000
}
```

---

## 7. API Endpoints Reference

### 7.1 Authentication (`/api/auth/`)

| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `POST` | `/api/auth/register.php` | Register new student profile (dispatches OTP) | No |
| `POST` | `/api/auth/verify_otp.php` | Verify 6-digit registration OTP | No |
| `POST` | `/api/auth/resend_otp.php` | Resend verification OTP code | No |
| `POST` | `/api/auth/login.php` | Login student/admin (revokes existing sessions) | No |
| `POST` | `/api/auth/verify_session.php` | Validate token and retrieve current user | Bearer Token |
| `POST` | `/api/auth/logout.php` | Invalidate current user session | Bearer Token |

#### Sample Login Request:
```http
POST /api/auth/login.php HTTP/1.1
Content-Type: application/json

{
  "email": "student@quizora.com",
  "password": "Password123#",
  "device_info": "Google Pixel 7 - Android 14"
}
```

#### Sample Login Response:
```json
{
  "success": true,
  "message": "Login successful.",
  "data": {
    "token": "7f8b9c0d1e2f3a4b5c6d7e8f90123456789abcdef0123456789abcdef0123456",
    "user": {
      "id": 14,
      "role": "STUDENT",
      "first_name": "Aarav",
      "middle_name": null,
      "last_name": "Sharma",
      "email": "student@quizora.com",
      "mobile_number": "9876543210",
      "location": "Mumbai",
      "class_id": 1,
      "class_name": "BCA - First Year",
      "approval_status": "APPROVED",
      "status": "ACTIVE"
    }
  },
  "error_code": null,
  "timestamp": 1726830000
}
```

---

### 7.2 Student Endpoints (`/api/student/`)

| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `GET` | `/api/student/dashboard.php` | High-level summary (counts, upcoming tests, notifications) | STUDENT |
| `GET` | `/api/student/tests.php` | List assigned tests with status filters (`UPCOMING`, `ACTIVE`, `COMPLETED`) | STUDENT |
| `GET` | `/api/student/test_details.php?test_id={id}` | View test rules and start prerequisites | STUDENT |
| `GET` | `/api/student/history.php` | Test participation history and published results | STUDENT |
| `GET` | `/api/student/profile.php` | Fetch student details and class enrollment | STUDENT |
| `POST` | `/api/student/update_profile.php` | Update mobile number and location | STUDENT |
| `POST` | `/api/student/feedback.php` | Submit experience feedback (1-5 stars) | STUDENT |
| `GET` | `/api/student/notifications.php` | View received announcements and alerts | STUDENT |
| `POST` | `/api/student/mark_notification_read.php` | Mark notification as read | STUDENT |

---

### 7.3 Test Execution & Evaluation (`/api/attempts/` & `/api/results/`)

| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `POST` | `/api/attempts/start.php` | Initiates test attempt; returns sanitized questions | STUDENT |
| `POST` | `/api/attempts/save_answer.php` | Autosaves selected option(s) and review flag | STUDENT |
| `POST` | `/api/attempts/submit.php` | Submits test; triggers authoritative server scoring | STUDENT |
| `GET` | `/api/results/view.php?test_id={id}` | Returns score, percentage, and questions (if published) | STUDENT |

#### Sample Start Test Response (Options sanitized of correct answer indicators):
```json
{
  "success": true,
  "message": "Test attempt started successfully.",
  "data": {
    "attempt_id": 42,
    "test_id": 5,
    "server_start_time": "2026-09-20 10:00:00",
    "server_deadline": "2026-09-20 11:00:00",
    "duration_minutes": 60,
    "total_questions": 25,
    "questions": [
      {
        "id": 101,
        "question_type": "SINGLE_MCQ",
        "question_text": "What is the time complexity of binary search on a sorted array?",
        "marks": 2.00,
        "options": [
          { "id": 401, "option_text": "O(1)", "option_order": 1 },
          { "id": 402, "option_text": "O(n)", "option_order": 2 },
          { "id": 403, "option_text": "O(log n)", "option_order": 3 },
          { "id": 404, "option_text": "O(n^2)", "option_order": 4 }
        ]
      }
    ]
  },
  "error_code": null,
  "timestamp": 1726830000
}
```

#### Sample Save Answer Payload:
```json
{
  "attempt_id": 42,
  "question_id": 101,
  "selected_option_ids": [403],
  "is_marked_for_review": false
}
```

---

### 7.4 Administration Endpoints (`/api/admin/`)

| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `GET` | `/api/admin/dashboard.php` | Real-time counts (students, active tests, pending approvals) | ADMIN |
| `GET` | `/api/admin/students.php` | List students with class and approval filters | ADMIN |
| `POST` | `/api/admin/approve_student.php` | Approve student registration | ADMIN |
| `POST` | `/api/admin/reject_student.php` | Reject student registration with reason | ADMIN |
| `POST` | `/api/admin/update_student_status.php`| Toggle student active/inactive status | ADMIN |
| `GET` | `/api/admin/classes.php` | List all academic classes and enrollment count | ADMIN |
| `POST` | `/api/admin/classes.php` | Create a new academic class | ADMIN |
| `GET` | `/api/admin/tests/list.php` | List all tests with question counts | ADMIN |
| `POST` | `/api/admin/tests/create.php` | Create test (`FIXED` or `FLEXIBLE` schedule) | ADMIN |
| `POST` | `/api/admin/tests/update.php` | Update test settings | ADMIN |
| `POST` | `/api/admin/tests/publish.php` | Publish draft test to students | ADMIN |
| `POST` | `/api/admin/tests/delete.php` | Archive/delete test (blocked if attempts exist) | ADMIN |
| `POST` | `/api/admin/tests/assign.php` | Assign test to entire class or specific students | ADMIN |
| `GET` | `/api/admin/tests/assignments.php` | List assignments and student attempt progress | ADMIN |
| `GET` | `/api/admin/tests/attempts.php` | Detailed attempt leaderboard & marks breakdown | ADMIN |
| `POST` | `/api/admin/tests/publish_results.php`| Toggle result release to students | ADMIN |
| `GET` | `/api/admin/tests/questions/list.php` | List questions and options for a test | ADMIN |
| `POST` | `/api/admin/tests/questions/add.php` | Add questions (`SINGLE_MCQ`, `MULTI_MCQ`, `TRUE_FALSE`) | ADMIN |
| `POST` | `/api/admin/tests/questions/update.php`| Modify question text, options, and marks | ADMIN |
| `POST` | `/api/admin/tests/questions/delete.php`| Remove question from test and recalculate total | ADMIN |
| `GET` | `/api/admin/feedback.php` | List submitted feedbacks | ADMIN |
| `POST` | `/api/admin/feedback/resolve.php` | Mark feedback reviewed/resolved with reply | ADMIN |
| `POST` | `/api/admin/notifications/broadcast.php`| Dispatch broadcast or targeted notifications | ADMIN |

---

### 7.5 Application Utility Endpoints (`/api/app/`)

| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `GET` | `/api/app/version.php?platform=ANDROID` | App update check and minimum version enforcement | No |

---

## 8. Deployment Checklist

1. **Web Server Setup**: Ensure all requests to `/api/*` route to PHP files or use a clean rewrite router.
2. **File Permissions**: Ensure PHP execution permissions are granted across `/backend/api/`.
3. **Database Migration**: Confirm all 16 tables exist and seed administrator (`admin@quizora.com`) is present.
4. **Admin Credential Rotation**: Change the initial administrator password immediately upon deployment.
5. **HTTPS Enforcement**: Ensure SSL/TLS termination on port 443 with HSTS headers enabled.
