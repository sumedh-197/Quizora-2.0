<?php
/**
 * Student Change Mobile API
 * POST /api/student/change_mobile.php
 * Checks SMS delivery infrastructure and routes requests securely.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$student = RoleMiddleware::requireStudent();
$input = Response::getJsonInput();

// SMS infrastructure check:
// Quizora backend currently utilizes SMTP for Email OTP.
// Telecom SMS Gateway (Twilio/Fast2SMS/MSG91) is not provisioned on this server.
Response::error(
    "SMS Gateway is not configured on this server. Mobile number updates require Administrator review via Profile Change Request under 'Edit Profile'.",
    "SMS_GATEWAY_NOT_CONFIGURED",
    501,
    [
        'sms_supported' => false,
        'alternative'   => 'PROFILE_CHANGE_REQUEST'
    ]
);
