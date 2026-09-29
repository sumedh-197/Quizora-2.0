# QUIZORA — Full Android ↔ PHP API Contract Specification

This document defines the verified, synchronized API contract between the Android client (Java/Retrofit) and the PHP Backend (`/backend/api/`).

---

## 1. Global Standards & Conventions

### 1.1 Response Envelope
All API endpoints return a standardized JSON envelope (`helpers/response.php` ↔ `ApiResponse<T>`):
```json
{
  "success": true,
  "message": "Human readable message",
  "data": { ... },
  "error_code": null,
  "timestamp": "YYYY-MM-DD HH:MM:SS"
}
```
In case of error (`success: false`):
```json
{
  "success": false,
  "message": "Error description",
  "data": null,
  "error_code": "SPECIFIC_ERROR_CODE",
  "timestamp": "YYYY-MM-DD HH:MM:SS"
}
```

### 1.2 Authentication & Headers
- **Protected Endpoints**: Require header `Authorization: Bearer <session_token>`.
- **Role Enforcement**: Checked via `RoleMiddleware` (`ROLE_STUDENT`, `ROLE_ADMIN`).
- **Single-Device Session Policy**: New logins revoke previous active sessions. Inactive or revoked sessions return HTTP 401 `SESSION_EXPIRED` or `UNAUTHORIZED`.
- **Account State Verification**: Active status (`status: ACTIVE`), email verification (`is_email_verified: 1`), and admin approval status (`approval_status: APPROVED`) are validated on authentication.

### 1.3 Data Type & Serializer Handling
- **Booleans / Integers**: Configured with tolerant TypeAdapters in `ApiClient.java` (`boolean.class` and `Boolean.class` handle JSON `1`/`0`, `"1"`/`"0"`, `"true"`/`"false"`, and boolean literals).
- **Date Format**: `yyyy-MM-dd HH:mm:ss`.

---

## 2. API Endpoints Catalog (58 Endpoints)

### 2.1 Public & Version APIs
| Endpoint | Method | Auth | Description | Request Fields | Response Fields |
|---|---|---|---|---|---|
| `api/app/version.php` | GET | None | Check app minimum version and update status | `platform` (query) | `version`: `min_version`, `latest_version`, `force_update`, `apk_url`, `release_notes` |
| `api/classes.php` | GET | None | List active classes for registration | None | `classes`: array of `{ id, class_name, academic_year, department, is_active }` |

### 2.2 Authentication & Security PIN (`/api/auth/`)
| Endpoint | Method | Auth | Description | Request Fields | Response Fields |
|---|---|---|---|---|---|
| `api/auth/register.php` | POST | None | Student self-registration | `first_name`, `last_name`, `email`, `password`, `mobile_number`, `location`, `class_id` | `user_id`, `email`, `is_email_verified`, `requires_otp`, `approval_status` |
| `api/auth/login.php` | POST | None | Password login | `email`, `password` | `token`, `user`: `{ id, role, first_name, last_name, email, mobile_number, location, class_id, class_name, has_pin }` |
| `api/auth/verify_otp.php` | POST | None | Verify registration or verification OTP | `email`, `otp` | `verified`: boolean |
| `api/auth/resend_otp.php` | POST | None | Resend registration OTP | `email` | `sent`: boolean, `cooldown_seconds` |
| `api/auth/forgot_password.php`| POST | None | Request password reset OTP | `email` | `otp_sent`: boolean |
| `api/auth/reset_password.php` | POST | None | Reset password using OTP | `email`, `otp` (or `token`), `new_password`, `confirm_password` (optional) | `updated`: boolean |
| `api/auth/change_password.php`| POST | Bearer | Change password (authenticated) | `current_password` (or `old_password`), `new_password`, `confirm_password` (optional) | `updated`: boolean |
| `api/auth/pin_set.php` | POST | Bearer | Set account 4-6 digit security PIN | `pin`, `confirm_pin` (optional) | `set`: boolean |
| `api/auth/pin_change.php` | POST | Bearer | Change security PIN | `current_pin` (or `old_pin`), `new_pin`, `confirm_pin` (optional) | `changed`: boolean |
| `api/auth/pin_forgot.php` | POST | None | Request PIN reset OTP | `email` | `otp_sent`: boolean |
| `api/auth/pin_reset.php` | POST | None | Reset security PIN using OTP | `email`, `otp` (or `token`), `new_pin`, `confirm_pin` (optional) | `reset`: boolean |
| `api/auth/pin_verify.php` | POST | Optional / Bearer | Dual-mode: PIN Quick-Login (`email`+`pin`) OR Sensitive Action Verification (`pin`) | `pin`, optional `email` | In login mode: `token`, `verified`, `user` object. In action mode: `verified`: true |
| `api/auth/verify_session.php` | GET | Bearer | Check if active bearer session is valid | None | `valid`: true, `user`: user object |
| `api/auth/logout.php` | POST | Bearer | Invalidate current bearer session | None | `logged_out`: true |

### 2.3 Student APIs (`/api/student/`)
| Endpoint | Method | Auth | Description | Request Fields | Response Fields |
|---|---|---|---|---|---|
| `api/student/dashboard.php` | GET | Bearer (Student) | Student home summary | None | `user`, `stats`: `{ completed_tests, pending_tests, average_percentage }`, `recent_attempts`, `upcoming_tests` |
| `api/student/tests.php` | GET | Bearer (Student) | Assigned and active tests | None | `tests`: array of `TestModel` |
| `api/student/test_details.php` | GET | Bearer (Student) | Details before taking test | `id` (query) | `test`: `{ id, title, subject, duration_minutes, total_marks, total_questions, instructions, is_attempted }` |
| `api/student/history.php` | GET | Bearer (Student) | Past test attempts | None | `history`: array of `HistoryAttemptModel` |
| `api/student/profile.php` | GET / POST | Bearer (Student) | View or update profile details | (POST): `first_name`, `last_name`, `mobile_number`, `location` | (GET): `user`: `UserModel` |
| `api/student/profile_request.php`| GET / POST | Bearer (Student) | Request class/academic update | (POST): `target_class_id`, `reason` | (GET): `requests`: list of requests |
| `api/student/notifications.php` | GET | Bearer (Student) | Student notifications feed | None | `notifications`: array of `NotificationModel` |
| `api/student/notifications/read.php` | POST | Bearer (Student) | Mark notification as read | `notification_id` | None |
| `api/student/feedback.php` | POST | Bearer (Student) | Submit feedback to admin | `category`, `rating`, `message` | `feedback_id`: int |

### 2.4 Test Attempts & Results (`/api/attempts/`, `/api/results/`)
| Endpoint | Method | Auth | Description | Request Fields | Response Fields |
|---|---|---|---|---|---|
| `api/attempts/start.php` | POST | Bearer (Student) | Begin test attempt | `test_id` | `attempt_id`, `test`: metadata, `questions`: array of questions with options (no correct option revealed) |
| `api/attempts/save_answer.php` | POST | Bearer (Student) | Autosave / update selected option | `attempt_id`, `question_id`, `selected_option_id` | None |
| `api/attempts/submit.php` | POST | Bearer (Student) | Complete and submit attempt | `attempt_id`, optional `answers` map | `attempt_id`, `score`, `total_marks`, `percentage`, `is_result_published` |
| `api/results/view.php` | GET | Bearer | View evaluated test results | `attempt_id` (query) | `TestResultModel`: attempt breakdown, score, answers review (if results published) |

### 2.5 Admin Management APIs (`/api/admin/`)
| Endpoint | Method | Auth | Description | Request Fields | Response Fields |
|---|---|---|---|---|---|
| `api/admin/dashboard.php` | GET | Bearer (Admin) | System statistics & counts | None | `AdminDashboardModel`: user stats, test stats, pending approvals |
| `api/admin/profile.php` | GET / POST | Bearer (Admin) | View or update admin profile | (POST): `first_name`, `last_name`, `mobile_number` | (GET): `user`: admin object |
| `api/admin/classes.php` | POST | Bearer (Admin) | Create a new class | `class_name`, `academic_year`, `department` | `class_id`, `class_name` |
| `api/admin/students.php` | GET | Bearer (Admin) | Search / filter student list | `approval_status`, `class_id` | `students`: array of `UserModel` |
| `api/admin/approve_student.php`| POST | Bearer (Admin) | Approve student registration | `user_id` | `user_id`, `approval_status`: "APPROVED" |
| `api/admin/reject_student.php` | POST | Bearer (Admin) | Reject student registration | `user_id`, `rejection_reason` | `user_id`, `approval_status`: "REJECTED" |
| `api/admin/student_status.php` | POST | Bearer (Admin) | Activate / Deactivate student | `user_id`, `status` ("ACTIVE"/"INACTIVE") | `user_id`, `status` |
| `api/admin/students/promote.php` | POST | Bearer (Admin) | Bulk promote students between classes | `student_ids`, `target_class_id`, `remarks`/`academic_year_note` | `promoted_count`, `target_class_id` |
| `api/admin/students/promotion_history.php` | GET | Bearer (Admin) | Audit trail of past promotions | None | `promotions`: list of promotion batches |
| `api/admin/groups.php` | GET / POST | Bearer (Admin) | List or create student groups | (POST): `group_name` (or `name`), `description` | (GET): `groups`: list of groups |
| `api/admin/groups/members.php` | GET / POST | Bearer (Admin) | View members (GET) or Add/Remove members (POST) | (GET): `group_id`. (POST): `group_id`, `student_ids`, `action` ("ADD"/"REMOVE") | (GET): `members`: list of students. (POST): `updated_count` |
| `api/admin/profile_requests.php` | GET | Bearer (Admin) | Review pending class changes | `status` (query) | `requests`: list of requests |
| `api/admin/profile_requests/review.php` | POST | Bearer (Admin) | Approve or reject profile change | `request_id`, `action` ("APPROVE"/"REJECT"), `remarks`/`rejection_reason` | `request_id`, `status` |
| `api/admin/tests.php` | GET | Bearer (Admin) | List all tests | None | `tests`: array of `AdminTestModel` |
| `api/admin/tests/create.php` | POST | Bearer (Admin) | Create a new test | `title`, `subject`, `duration_minutes`, `total_marks`, `instructions` | `test_id`: int |
| `api/admin/tests/update.php` | POST | Bearer (Admin) | Update test details | `test_id`, `title`, `subject`, `duration_minutes`, etc. | `test_id`: int |
| `api/admin/tests/delete.php` | POST | Bearer (Admin) | Delete a draft/unpublished test | `test_id` | `deleted`: true |
| `api/admin/tests/publish.php` | POST | Bearer (Admin) | Publish/unpublish test for students | `test_id`, `publish` (boolean) | `test_id`, `is_published`: boolean |
| `api/admin/tests/questions.php`| GET | Bearer (Admin) | View questions for a test | `test_id` (query) | `questions`: array of `AdminQuestionModel` with options |
| `api/admin/tests/questions/add.php` | POST | Bearer (Admin) | Add question with 4 options | `test_id`, `question_text`, `marks`, `options` | `question_id`: int |
| `api/admin/tests/questions/update.php` | POST | Bearer (Admin) | Update question and options | `question_id`, `question_text`, `marks`, `options` | `question_id`: int |
| `api/admin/tests/questions/delete.php` | POST | Bearer (Admin) | Delete a question | `question_id` | `deleted`: true |
| `api/admin/tests/assignments.php` | GET | Bearer (Admin) | List classes/groups assigned | `test_id` (query) | `assignments`: list of assignments |
| `api/admin/tests/assign.php` | POST | Bearer (Admin) | Assign test to classes or groups | `test_id`, `assigned_classes`, `assigned_groups` | `assigned`: true |
| `api/admin/tests/attempts.php` | GET | Bearer (Admin) | View student attempts for a test | `test_id` (query) | `test`: test info, `attempts`: list of student attempts with scores |
| `api/admin/tests/publish_results.php` | POST | Bearer (Admin) | Publish evaluated scores | `test_id`, `publish` (boolean) | `test_id`, `is_result_published`: boolean |
| `api/admin/notifications/broadcast.php` | POST | Bearer (Admin) | Broadcast or target notification | `title`, `message`, `category`, `student_ids`, `group_id`, `class_id` | `notification_id`, `recipients_count` |
| `api/admin/feedback.php` | GET | Bearer (Admin) | List student feedbacks | `status` (query) | `feedbacks`: list of student feedback items with ratings |
| `api/admin/feedback/resolve.php` | POST | Bearer (Admin) | Reply and resolve feedback | `feedback_id`, `admin_reply`, `status` ("REVIEWED"/"RESOLVED") | `resolved`: true |

---

## 3. Verification & Compliance Confirmation

- **100% Endpoint Match**: All 58 Android Retrofit API definitions match the exact HTTP method and URL path of the PHP backend.
- **Data Type Alignment**: Configured Gson with custom `BooleanTypeAdapter` and `IntegerTypeAdapter` in `ApiClient.java`, allowing bidirectional resilience against JSON number vs boolean representations (`0`/`1` vs `false`/`true`).
- **Parameter Aliasing**: Backend endpoints accept both legacy and modern field names (e.g., `token`/`otp`, `old_pin`/`current_pin`, `remarks`/`rejection_reason`/`academic_year_note`, `group_name`/`name`).
- **Security & RBAC**: Admin actions enforce `RoleMiddleware::requireAdmin()`, single-device session tokens use SHA-256 hash lookups, and student operations strictly verify user status and permissions.
