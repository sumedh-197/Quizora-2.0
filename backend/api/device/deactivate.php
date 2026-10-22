<?php
/**
 * Device Token Deactivation API
 * POST /api/device/deactivate.php
 *
 * Deactivates an FCM device token upon user logout to prevent cross-account notification delivery.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$user = AuthMiddleware::authenticate();
$input = Response::getJsonInput();

Validator::requireFields($input, ['fcm_token']);

$fcmToken = trim((string)$input['fcm_token']);
if (empty($fcmToken)) {
    Response::error("FCM device token is required.", "MISSING_TOKEN", 422);
}

$pdo = Database::getConnection();

try {
    $stmt = $pdo->prepare("
        UPDATE user_device_tokens
        SET is_active = 0, last_seen_at = NOW()
        WHERE fcm_token = :token AND user_id = :user_id
    ");

    $stmt->execute([
        ':token'   => $fcmToken,
        ':user_id' => (int)$user['id']
    ]);

    Response::success("Device token deactivated successfully.", [
        'deactivated' => true
    ]);
} catch (Throwable $e) {
    error_log("[DeviceToken API] Error deactivating token: " . $e->getMessage());
    Response::error("Failed to deactivate device token.", "DEACTIVATION_FAILED", 500);
}
