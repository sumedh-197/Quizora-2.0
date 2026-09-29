<?php
/**
 * Reset Password API
 * POST /api/auth/reset_password.php
 *
 * Verifies OTP code, validates password complexity, updates BCrypt password_hash,
 * and terminates active sessions under the single-device security policy.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/otp_service.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$input = Response::getJsonInput();
Validator::requireFields($input, ['email', 'new_password']);

$email = Validator::validateEmail((string)$input['email']);
$otpCandidate = trim((string)($input['otp'] ?? $input['token'] ?? ''));
if (empty($otpCandidate)) {
    Response::error("Verification code (OTP) is required.", "MISSING_REQUIRED_FIELD", 422);
}
$newPassword = (string)$input['new_password'];
$confirmPassword = (string)($input['confirm_password'] ?? $newPassword);

Validator::validatePassword($newPassword);

if ($newPassword !== $confirmPassword) {
    Response::error("Passwords do not match.", "PASSWORD_MISMATCH", 422);
}

$pdo = Database::getConnection();

// Check user
$userStmt = $pdo->prepare("SELECT id, status, is_email_verified FROM users WHERE email = :email LIMIT 1");
$userStmt->execute([':email' => $email]);
$user = $userStmt->fetch();

if (!$user) {
    Response::error("Account not found.", "USER_NOT_FOUND", 404);
}

if ($user['status'] !== USER_ACTIVE) {
    Response::error("Your account has been deactivated. Please contact support.", "ACCOUNT_INACTIVE", 403);
}

// Verify OTP via OtpService (marks OTP used atomically on success)
OtpService::verifyOtp($email, $otpCandidate, OTP_PURPOSE_PASSWORD_RESET, true);

// Hash new password
$newPasswordHash = password_hash($newPassword, PASSWORD_BCRYPT, ['cost' => 12]);
if ($newPasswordHash === false) {
    Response::error("Failed to secure new password.", "HASH_ERROR", 500);
}

$userId = (int)$user['id'];

$pdo->beginTransaction();
try {
    // 1. Update password
    $updateStmt = $pdo->prepare("
        UPDATE users
        SET password_hash = :hash, updated_at = NOW()
        WHERE id = :id
    ");
    $updateStmt->execute([
        ':hash' => $newPasswordHash,
        ':id'   => $userId
    ]);

    // 2. Security Policy: Invalidate all existing active sessions
    $revokeStmt = $pdo->prepare("
        UPDATE user_sessions
        SET is_active = 0, revoked_at = NOW()
        WHERE user_id = :user_id AND is_active = 1
    ");
    $revokeStmt->execute([':user_id' => $userId]);

    $pdo->commit();

    ActivityLogger::log($userId, 'PASSWORD_RESET_SUCCESS', 'USER', $userId, [
        'email' => $email
    ]);

    Response::success("Password has been successfully reset. Please log in with your new password.");
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Password reset failed: " . $e->getMessage());
    Response::error("An error occurred while resetting password.", "SERVER_ERROR", 500);
}
