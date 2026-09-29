<?php
/**
 * Reset Security PIN API
 * POST /api/auth/pin_reset.php
 *
 * Verifies OTP code with purpose PIN_RESET, validates new PIN, and saves BCrypt hash.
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
Validator::requireFields($input, ['email', 'new_pin']);

$email = Validator::validateEmail((string)$input['email']);
$otpCandidate = trim((string)($input['otp'] ?? $input['token'] ?? ''));
if (empty($otpCandidate)) {
    Response::error("Verification code (OTP) is required.", "MISSING_REQUIRED_FIELD", 422);
}
$newPin = trim((string)$input['new_pin']);
$confirmPin = trim((string)($input['confirm_pin'] ?? $newPin));

if (!preg_match('/^\d{4,6}$/', $newPin)) {
    Response::error("New security PIN must be 4 to 6 numeric digits.", "INVALID_PIN_FORMAT", 422);
}

if ($newPin !== $confirmPin) {
    Response::error("PINs do not match.", "PIN_MISMATCH", 422);
}

$pdo = Database::getConnection();

// Check user
$userStmt = $pdo->prepare("SELECT id, status FROM users WHERE email = :email LIMIT 1");
$userStmt->execute([':email' => $email]);
$user = $userStmt->fetch();

if (!$user) {
    Response::error("Account not found.", "USER_NOT_FOUND", 404);
}

if ($user['status'] !== USER_ACTIVE) {
    Response::error("Your account has been deactivated. Please contact support.", "ACCOUNT_INACTIVE", 403);
}

// Verify OTP via OtpService (marks OTP used atomically)
OtpService::verifyOtp($email, $otpCandidate, OTP_PURPOSE_PIN_RESET, true);

$newPinHash = password_hash($newPin, PASSWORD_BCRYPT, ['cost' => 12]);
if ($newPinHash === false) {
    Response::error("Failed to secure new PIN.", "HASH_ERROR", 500);
}

$userId = (int)$user['id'];
$updateStmt = $pdo->prepare("UPDATE users SET pin_hash = :pin_hash, updated_at = NOW() WHERE id = :id");
$updateStmt->execute([
    ':pin_hash' => $newPinHash,
    ':id'       => $userId
]);

ActivityLogger::log($userId, 'PIN_RESET_SUCCESS', 'USER', $userId, [
    'email' => $email
]);

Response::success("Security PIN successfully reset.");
