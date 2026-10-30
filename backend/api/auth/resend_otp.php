<?php
/**
 * Resend OTP API
 * POST /api/auth/resend_otp.php
 *
 * Dispatches a new 6-digit verification code using Gmail SMTP.
 * Enforces purpose validation, account status check, and 60-second cooldown.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/otp_service.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$input = Response::getJsonInput();
Validator::requireFields($input, ['email']);
$email = Validator::validateEmail((string)$input['email']);

$purpose = isset($input['purpose']) && in_array(strtoupper((string)$input['purpose']), OtpService::ALLOWED_PURPOSES, true)
    ? strtoupper((string)$input['purpose'])
    : OTP_PURPOSE_REGISTRATION;

$pdo = Database::getConnection();

// Check user existence
$userStmt = $pdo->prepare("SELECT id, first_name, is_email_verified, status FROM users WHERE email = :email");
$userStmt->execute([':email' => $email]);
$user = $userStmt->fetch();

if (!$user) {
    // Generic anti-enumeration response for password/PIN reset; specific error for registration
    if ($purpose === OTP_PURPOSE_REGISTRATION) {
        Response::error("No registration found with this email address.", "USER_NOT_FOUND", 404);
    } else {
        Response::success("If an active account exists with this email address, a new verification code has been dispatched.");
    }
}

if ($purpose === OTP_PURPOSE_REGISTRATION && (int)$user['is_email_verified'] === 1) {
    Response::error("Email address has already been verified.", "ALREADY_VERIFIED", 400);
}

if ($user['status'] !== USER_ACTIVE) {
    Response::error("Your account has been deactivated. Please contact support.", "ACCOUNT_INACTIVE", 403);
}

// Generate & send OTP via centralized OtpService
try {
    $sent = OtpService::createAndSendOtp(
        $email,
        $purpose,
        (string)$user['first_name']
    );

    if (!$sent) {
        Response::error(
            "Unable to dispatch verification email. Please verify your connection and try again.",
            "OTP_EMAIL_FAILED",
            503
        );
    }

    Response::success("A new verification code has been dispatched to your email address.");
} catch (Throwable $e) {
    error_log("Resend OTP error: " . $e->getMessage());
    Response::error(
        "Unable to dispatch verification email. Please verify your connection and try again.",
        "OTP_EMAIL_FAILED",
        503
    );
}
