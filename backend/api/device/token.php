<?php
/**
 * Device Token Registration API
 * POST /api/device/token.php
 *
 * Securely associates an FCM registration token with the authenticated student or admin user.
 * Idempotently updates the user association and activates the token.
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
if (empty($fcmToken) || strlen($fcmToken) < 10 || strlen($fcmToken) > 255) {
    Response::error("Invalid FCM device token.", "INVALID_TOKEN", 422);
}

$platform = isset($input['platform']) ? strtoupper(trim((string)$input['platform'])) : 'ANDROID';
if ($platform !== 'ANDROID' && $platform !== 'IOS' && $platform !== 'WEB') {
    $platform = 'ANDROID';
}

$deviceInfo = isset($input['device_info']) ? mb_substr(trim((string)$input['device_info']), 0, 255) : null;

$pdo = Database::getConnection();

try {
    // Idempotent upsert: if token exists for another user on the same physical device,
    // it automatically transfers ownership to the newly logged-in user and activates it.
    $stmt = $pdo->prepare("
        INSERT INTO user_device_tokens (user_id, fcm_token, platform, device_info, is_active, last_seen_at)
        VALUES (:user_id, :token, :platform, :device_info, 1, NOW())
        ON DUPLICATE KEY UPDATE
          user_id = VALUES(user_id),
          platform = VALUES(platform),
          device_info = VALUES(device_info),
          is_active = 1,
          last_seen_at = NOW()
    ");

    $stmt->execute([
        ':user_id'     => (int)$user['id'],
        ':token'       => $fcmToken,
        ':platform'    => $platform,
        ':device_info' => $deviceInfo
    ]);

    Response::success("Device token registered successfully.", [
        'user_id'    => (int)$user['id'],
        'registered' => true
    ]);
} catch (Throwable $e) {
    error_log("[DeviceToken API] Error registering token: " . $e->getMessage());
    Response::error("Failed to register device token.", "TOKEN_REGISTRATION_FAILED", 500);
}
