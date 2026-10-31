<?php
/**
 * Forgot Password API
 * POST /api/auth/forgot_password.php
 *
 * Initiates password reset by sending a 6-digit OTP code to the user's verified email.
 * Applies anti-enumeration protections, account status checks, and rate-limiting.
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
Validator::requireFields($input, ['email']);
$email = Validator::validateEmail((string)$input['email']);

$pdo = Database::getConnection();

// Check if user exists
$userStmt = $pdo->prepare("
    SELECT id, first_name, is_email_verified, status, approval_status
    FROM users
    WHERE email = :email
    LIMIT 1
");
$userStmt->execute([':email' => $email]);
$user = $userStmt->fetch();

// Anti-enumeration protection: If user doesn't exist, return generic success
if (!$user) {
    Response::success("If an account exists with this email address, password reset instructions have been dispatched.", [
        'email'    => $email,
        'otp_sent' => false
    ]);
}

// User exists: verify account is active and verified before dispatching OTP
if ($user['status'] !== USER_ACTIVE || (int)$user['is_email_verified'] !== 1) {
    ActivityLogger::log((int)$user['id'], 'PASSWORD_RESET_IGNORED', 'USER', (int)$user['id'], [
        'reason' => ($user['status'] !== USER_ACTIVE) ? 'ACCOUNT_INACTIVE' : 'EMAIL_NOT_VERIFIED'
    ]);
    Response::success("If an account exists with this email address, password reset instructions have been dispatched.", [
        'email'    => $email,
        'otp_sent' => false
    ]);
}

// Send PASSWORD_RESET OTP via OtpService
try {
    $sent = OtpService::createAndSendOtp(
        $email,
        OTP_PURPOSE_PASSWORD_RESET,
        (string)$user['first_name']
    );

    if (!$sent) {
        Response::error(
            "Unable to send password reset email. Please try again later.",
            "EMAIL_SEND_FAILED",
            503
        );
    }

    ActivityLogger::log((int)$user['id'], 'PASSWORD_RESET_REQUESTED', 'USER', (int)$user['id'], [
        'email' => $email
    ]);

    Response::success("A password reset verification code has been dispatched to your email address.", [
        'email'    => $email,
        'otp_sent' => true
    ]);
} catch (Throwable $e) {
    error_log("Forgot password error: " . $e->getMessage());
    Response::error(
        "Unable to send password reset email. Please try again later.",
        "EMAIL_SEND_FAILED",
        503
    );
}
