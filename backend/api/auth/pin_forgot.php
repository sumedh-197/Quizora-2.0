<?php
/**
 * Forgot Security PIN API
 * POST /api/auth/pin_forgot.php
 *
 * Initiates PIN reset by dispatching a 6-digit verification code to the verified user email.
 * Can be called with user email, or authenticated with Bearer token.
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

// Check user
$stmt = $pdo->prepare("
    SELECT id, first_name, is_email_verified, status, pin_hash
    FROM users
    WHERE email = :email
    LIMIT 1
");
$stmt->execute([':email' => $email]);
$user = $stmt->fetch();

// Anti-enumeration: Return generic success if account does not exist
if (!$user) {
    Response::success("If an active account exists with this email address, a PIN reset verification code has been dispatched.");
}

if ($user['status'] !== USER_ACTIVE) {
    Response::error("Your account has been deactivated. Please contact support.", "ACCOUNT_INACTIVE", 403);
}

if ((int)$user['is_email_verified'] !== 1) {
    Response::error("Please verify your email address first.", "EMAIL_NOT_VERIFIED", 403);
}

try {
    $sent = OtpService::createAndSendOtp(
        $email,
        OTP_PURPOSE_PIN_RESET,
        (string)$user['first_name']
    );

    if (!$sent) {
        Response::error(
            "Unable to send PIN reset verification code. Please check your connection and try again.",
            "EMAIL_SEND_FAILED",
            503
        );
    }

    ActivityLogger::log((int)$user['id'], 'PIN_RESET_REQUESTED', 'USER', (int)$user['id'], [
        'email' => $email
    ]);

    Response::success("If an active account exists with this email address, a PIN reset verification code has been dispatched.", [
        'email' => $email
    ]);
} catch (Throwable $e) {
    error_log("PIN forgot error: " . $e->getMessage());
    Response::error(
        "Unable to send PIN reset verification code. Please check your connection and try again.",
        "EMAIL_SEND_FAILED",
        503
    );
}
