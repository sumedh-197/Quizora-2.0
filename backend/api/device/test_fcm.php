<?php
/**
 * GET/POST api/device/test_fcm.php
 * Diagnostic endpoint for FCM push delivery, credential loading, and outbound connectivity.
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/fcm_sender.php';
require_once __DIR__ . '/../../config/database.php';

Response::init();

if ($_SERVER['REQUEST_METHOD'] !== 'POST' && $_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET to inspect diagnostics or POST to dispatch a test push.", "METHOD_NOT_ALLOWED", 405);
}

try {
    // 1. Separate credential verification from network connectivity
    $credCheck = FcmSender::testCredentials();
    $networkCheck = FcmSender::testOutboundConnectivity();

    // 2. Determine authentication status safely without triggering 401 for GET diagnostics
    $currentUser = null;
    $authError = null;

    $hasAuthHeader = !empty($_SERVER['HTTP_AUTHORIZATION']) 
        || !empty($_SERVER['REDIRECT_HTTP_AUTHORIZATION']) 
        || (function_exists('getallheaders') && (!empty(getallheaders()['Authorization']) || !empty(getallheaders()['authorization'])));

    if ($hasAuthHeader) {
        try {
            $currentUser = AuthMiddleware::authenticate();
        } catch (Throwable $authEx) {
            $authError = $authEx->getMessage();
        }
    }

    // On POST requests (sending a test push notification), authentication is strictly required
    if ($_SERVER['REQUEST_METHOD'] === 'POST') {
        if (!$currentUser) {
            Response::error(
                "Authentication required to dispatch push notifications. Pass 'Authorization: Bearer <token>' header.",
                "UNAUTHORIZED",
                401
            );
        }
    }

    // 3. Query active device tokens for the authenticated user (if logged in)
    $activeDevices = [];
    $pdo = null;

    try {
        $pdo = Database::getConnection();

        // Self-healing table check: ensure user_device_tokens table exists with matching schema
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

        // Global count of all active devices registered across the system
        $totalSystemTokens = 0;
        try {
            $countStmt = $pdo->query("SELECT COUNT(*) FROM user_device_tokens WHERE is_active = 1");
            $totalSystemTokens = (int)$countStmt->fetchColumn();
        } catch (Throwable $ignored) {}

        if ($currentUser) {
            $stmt = $pdo->prepare("
                SELECT id, platform, device_info, is_active, created_at, last_seen_at,
                       CONCAT(SUBSTRING(fcm_token, 1, 14), '...', SUBSTRING(fcm_token, -10)) as masked_token
                FROM user_device_tokens
                WHERE user_id = :user_id AND is_active = 1
                ORDER BY last_seen_at DESC
            ");
            $stmt->execute([':user_id' => (int)$currentUser['id']]);
            $activeDevices = $stmt->fetchAll(PDO::FETCH_ASSOC);
        }
    } catch (Throwable $dbEx) {
        error_log("[Quizora FCM] Database query warning: " . $dbEx->getMessage());
    }

    // 4. Handle POST test push dispatch
    $sendResult = null;
    $statusMessage = "FCM diagnostics retrieved successfully.";

    if ($_SERVER['REQUEST_METHOD'] === 'POST') {
        $userId = (int)$currentUser['id'];

        if (!$credCheck['configured']) {
            Response::error(
                "Firebase service-account credentials are not configured or invalid. " . ($credCheck['error'] ?? 'Ensure backend/config/fcm.local.php is set up.'),
                "FCM_CREDENTIALS_INVALID",
                400,
                [
                    'credentials_test' => $credCheck,
                    'network_test' => $networkCheck
                ]
            );
        }

        if (empty($activeDevices)) {
            Response::error(
                "No active FCM device tokens registered for your account. Please log into the Quizora mobile app on a physical device to synchronize your device token.",
                "NO_DEVICE_TOKENS",
                404,
                [
                    'user_id' => $userId,
                    'credentials_test' => $credCheck,
                    'network_test' => $networkCheck
                ]
            );
        }

        $testTitle = "Quizora Push Test";
        $testBody = "FCM push notifications are working correctly! Sent at " . date('H:i:s');
        $testPayload = [
            'type'        => 'TEST_NOTIFICATION',
            'category'    => 'ANNOUNCEMENT',
            'channel_id'  => 'quizora_general_notifications',
            'timestamp'   => (string)time()
        ];

        $sendResult = FcmSender::sendToUserDetailed($userId, $testTitle, $testBody, $testPayload);

        if (!empty($sendResult['success'])) {
            $statusMessage = "Test push notification dispatched successfully to {$sendResult['sent_count']} device(s).";
        } else {
            $statusMessage = "Push dispatch failed: " . ($sendResult['error'] ?? 'Unknown dispatch error');
        }
    }

    // 5. Construct safe, structured response
    $authData = [
        'is_authenticated' => ($currentUser !== null),
        'user_id'          => $currentUser ? (int)$currentUser['id'] : null,
        'role'             => $currentUser ? $currentUser['role'] : null,
        'notice'           => $currentUser 
            ? "Authenticated as {$currentUser['role']} (#{$currentUser['id']})" 
            : "No active session provided. Pass 'Authorization: Bearer <token>' to view your device tokens or send a test push."
    ];

    Response::success($statusMessage, [
        'php_environment' => [
            'php_version'       => PHP_VERSION,
            'openssl_installed' => function_exists('openssl_sign'),
            'curl_installed'    => function_exists('curl_init')
        ],
        'credentials_test'       => $credCheck,
        'network_connectivity'   => $networkCheck,
        'authentication'         => $authData,
        'system_active_device_count'  => $totalSystemTokens,
        'account_active_device_count' => count($activeDevices),
        'active_device_count'         => count($activeDevices),
        'registered_devices'          => $activeDevices,
        'send_result'                 => $sendResult
    ]);

} catch (Throwable $e) {
    error_log("[Quizora FCM Fatal Error] " . $e->getMessage() . " in " . $e->getFile() . " on line " . $e->getLine());

    Response::error(
        "FCM diagnostic encountered an unexpected error: " . $e->getMessage(),
        "DIAGNOSTIC_ERROR",
        500
    );
}
