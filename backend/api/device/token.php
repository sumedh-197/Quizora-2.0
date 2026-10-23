<?php
/**
 * Device Token Registration API
 * POST /api/device/token.php
 *
 * Securely associates an FCM registration token with the authenticated student or admin user.
 * Idempotently updates user association and activates the token.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';

Response::init();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$user = AuthMiddleware::authenticate();
$input = Response::getJsonInput();

Validator::requireFields($input, ['fcm_token']);

$fcmToken = trim((string)$input['fcm_token']);
if (empty($fcmToken) || strlen($fcmToken) < 10 || strlen($fcmToken) > 1024) {
    Response::error("Invalid FCM device token format.", "INVALID_TOKEN", 422);
}

$platform = isset($input['platform']) ? strtoupper(trim((string)$input['platform'])) : 'ANDROID';
if ($platform !== 'ANDROID' && $platform !== 'IOS' && $platform !== 'WEB') {
    $platform = 'ANDROID';
}

$deviceInfo = isset($input['device_info']) ? mb_substr(trim((string)$input['device_info']), 0, 255) : null;

$pdo = Database::getConnection();

try {
    // 1. Self-healing table assurance: Ensure user_device_tokens exists
    $pdo->exec("
        CREATE TABLE IF NOT EXISTS user_device_tokens (
          id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
          user_id BIGINT UNSIGNED NOT NULL,
          fcm_token VARCHAR(500) NOT NULL,
          platform VARCHAR(20) NOT NULL DEFAULT 'ANDROID',
          device_info VARCHAR(255) NULL DEFAULT NULL,
          is_active TINYINT(1) NOT NULL DEFAULT 1,
          last_seen_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
          created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
          PRIMARY KEY (id),
          UNIQUE KEY uk_fcm_token (fcm_token(191)),
          KEY idx_tokens_user_active (user_id, is_active)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
    ");

    // 2. Idempotent upsert: if token exists for another user on the same physical device,
    // it transfers ownership to the newly authenticated user and activates it.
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
        'platform'   => $platform,
        'registered' => true
    ]);
} catch (Throwable $e) {
    error_log("[DeviceToken API] Error registering token: " . $e->getMessage());
    Response::error("Failed to register device token: " . $e->getMessage(), "TOKEN_REGISTRATION_FAILED", 500);
}
