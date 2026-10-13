<?php
/**
 * Student Change Email API
 * POST /api/student/change_email.php
 * Action 1: REQUEST_OTP (validates new email, sends OTP via OtpService/Mailer)
 * Action 2: VERIFY_AND_CHANGE (verifies OTP, updates email in users table)
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/otp_service.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$student = RoleMiddleware::requireStudent();
$studentId = $student['id'];
$input = Response::getJsonInput();

$action = isset($input['action']) ? strtoupper(trim((string)$input['action'])) : 'REQUEST_OTP';
$pdo = Database::getConnection();

if ($action === 'REQUEST_OTP') {
    Validator::requireFields($input, ['new_email']);
    $newEmail = strtolower(trim((string)$input['new_email']));

    if (!filter_var($newEmail, FILTER_VALIDATE_EMAIL)) {
        Response::error("Please enter a valid email address.", "INVALID_EMAIL", 422);
    }

    if ($newEmail === strtolower($student['email'])) {
        Response::error("New email must be different from your current email.", "SAME_EMAIL", 422);
    }

    // Check if new email is already taken by another account
    $stmt = $pdo->prepare("SELECT id FROM users WHERE email = :email AND id != :id");
    $stmt->execute([':email' => $newEmail, ':id' => $studentId]);
    if ($stmt->fetch()) {
        Response::error("This email address is already registered to another account.", "EMAIL_ALREADY_EXISTS", 409);
    }

    // Dispatch OTP using OtpService
    try {
        $sent = OtpService::createAndSendOtp($newEmail, OTP_PURPOSE_REGISTRATION, $student['first_name'] ?? 'Student', $pdo);
        if (!$sent) {
            Response::error("Failed to send verification code. Please check email address and try again.", "MAIL_SEND_FAILED", 500);
        }
    } catch (Exception $e) {
        Response::error($e->getMessage(), "OTP_SEND_ERROR", 400);
    }

    Response::success("Verification code sent to " . $newEmail . ". Please check your inbox.", [
        'email' => $newEmail,
        'resend_cooldown_seconds' => OTP_RESEND_COOLDOWN_SECONDS
    ]);
}

if ($action === 'VERIFY_AND_CHANGE') {
    Validator::requireFields($input, ['new_email', 'otp']);
    $newEmail = strtolower(trim((string)$input['new_email']));
    $otp = trim((string)$input['otp']);

    if (!filter_var($newEmail, FILTER_VALIDATE_EMAIL)) {
        Response::error("Please enter a valid email address.", "INVALID_EMAIL", 422);
    }

    if (!preg_match('/^\d{6}$/', $otp)) {
        Response::error("Verification code must be exactly 6 digits.", "INVALID_OTP_FORMAT", 422);
    }

    // Verify OTP
    OtpService::verifyOtp($newEmail, $otp, OTP_PURPOSE_REGISTRATION, true);

    $pdo->beginTransaction();
    try {
        // Final uniqueness check with lock
        $stmt = $pdo->prepare("SELECT id FROM users WHERE email = :email AND id != :id FOR UPDATE");
        $stmt->execute([':email' => $newEmail, ':id' => $studentId]);
        if ($stmt->fetch()) {
            $pdo->rollBack();
            Response::error("This email address is already registered to another account.", "EMAIL_ALREADY_EXISTS", 409);
        }

        $oldEmail = $student['email'];
        $update = $pdo->prepare("UPDATE users SET email = :new_email, is_email_verified = 1 WHERE id = :id");
        $update->execute([':new_email' => $newEmail, ':id' => $studentId]);

        $pdo->commit();

        ActivityLogger::log($studentId, 'EMAIL_CHANGED', 'USER', $studentId, [
            'old_email' => $oldEmail,
            'new_email' => $newEmail
        ]);

        Response::success("Email address updated successfully.", [
            'email' => $newEmail
        ]);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) {
            $pdo->rollBack();
        }
        error_log("Change email failure: " . $e->getMessage());
        Response::error("Failed to update email address.", "UPDATE_FAILED", 500);
    }
}

Response::error("Invalid action. Must be REQUEST_OTP or VERIFY_AND_CHANGE.", "INVALID_ACTION", 422);
