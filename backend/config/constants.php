<?php
/**
 * Application Constants
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

// Set authoritative application timezone to Asia/Kolkata
date_default_timezone_set('Asia/Kolkata');

// App metadata
define('APP_NAME', 'Quizora');
define('APP_VERSION', '2.0.0');

// Environment
define('APP_ENV', getenv('APP_ENV') ?: 'production'); // 'production' or 'development'

// Roles (Strictly STUDENT and ADMIN - NO TEACHER)
define('ROLE_STUDENT', 'STUDENT');
define('ROLE_ADMIN', 'ADMIN');

// Approval Status
define('STATUS_PENDING', 'PENDING');
define('STATUS_APPROVED', 'APPROVED');
define('STATUS_REJECTED', 'REJECTED');

// User Status
define('USER_ACTIVE', 'ACTIVE');
define('USER_INACTIVE', 'INACTIVE');

// OTP Security Parameters
define('OTP_EXPIRY_MINUTES', 10);
define('OTP_MAX_ATTEMPTS', 5);
define('OTP_RESEND_COOLDOWN_SECONDS', 60);

// OTP Purposes
define('OTP_PURPOSE_REGISTRATION', 'REGISTRATION');
define('OTP_PURPOSE_PASSWORD_RESET', 'PASSWORD_RESET');
define('OTP_PURPOSE_PIN_RESET', 'PIN_RESET');
define('OTP_PURPOSE_PIN_CHANGE', 'PIN_CHANGE');

// Session Security
define('SESSION_LIFETIME_HOURS', 72);

// Test Schedule Modes
define('SCHEDULE_FIXED', 'FIXED');
define('SCHEDULE_FLEXIBLE', 'FLEXIBLE');

// Test Statuses
define('TEST_DRAFT', 'DRAFT');
define('TEST_PUBLISHED', 'PUBLISHED');
define('TEST_COMPLETED', 'COMPLETED');
define('TEST_ARCHIVED', 'ARCHIVED');

// Test Result Modes (INSTANT: Auto-releases score/review on submit; MANUAL: held until Admin toggles)
define('RESULT_MODE_INSTANT', 'INSTANT');
define('RESULT_MODE_MANUAL', 'MANUAL');

// Question Types
define('TYPE_SINGLE_MCQ', 'SINGLE_MCQ');
define('TYPE_MULTI_MCQ', 'MULTI_MCQ');
define('TYPE_TRUE_FALSE', 'TRUE_FALSE');

// Attempt Statuses
define('ATTEMPT_IN_PROGRESS', 'IN_PROGRESS');
define('ATTEMPT_SUBMITTED', 'SUBMITTED');
define('ATTEMPT_TIMED_OUT', 'TIMED_OUT');

// Assignment Sources
define('ASSIGNMENT_SOURCE_INDIVIDUAL', 'INDIVIDUAL');
define('ASSIGNMENT_SOURCE_CLASS', 'CLASS');
define('ASSIGNMENT_SOURCE_GROUP', 'GROUP');

// Profile Change Request Statuses
define('PROFILE_REQ_PENDING', 'PENDING');
define('PROFILE_REQ_APPROVED', 'APPROVED');
define('PROFILE_REQ_REJECTED', 'REJECTED');

// CORS allowed origins (override in .env or web server)
define('CORS_ALLOWED_ORIGIN', getenv('CORS_ALLOWED_ORIGIN') ?: '*');

// Firebase Cloud Messaging (FCM) Configuration
define('FCM_PROJECT_ID', getenv('FCM_PROJECT_ID') ?: 'quizora-e0c94');
define('FCM_CREDENTIALS_FILE', getenv('FCM_CREDENTIALS_FILE') ?: __DIR__ . '/firebase_service_account.json');
