<?php
/**
 * Admin FCM Push Diagnostics & Test API
 * GET  /api/admin/notifications/test_fcm.php -> Status, active token stats, credentials status
 * POST /api/admin/notifications/test_fcm.php -> Send test push to admin's own devices or all admins
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/fcm_sender.php';
require_once __DIR__ . '/../../../config/database.php';

$admin = RoleMiddleware::requireAdmin();
$adminId = (int)$admin['id'];
$pdo = Database::getConnection();

$diagnostics = FcmSender::getDiagnostics();

// Query device token statistics
$stats = [
    'total_active_tokens' => 0,
    'students_with_tokens' => 0,
    'admins_with_tokens' => 0,
    'current_admin_tokens' => 0
];

try {
    $statStmt = $pdo->query("
        SELECT 
            COUNT(udt.id) as total_tokens,
            COUNT(DISTINCT CASE WHEN u.role = 'STUDENT' THEN udt.user_id END) as student_users,
            COUNT(DISTINCT CASE WHEN u.role = 'ADMIN' THEN udt.user_id END) as admin_users
        FROM user_device_tokens udt
        JOIN users u ON u.id = udt.user_id
        WHERE udt.is_active = 1 AND u.status = 'ACTIVE'
    ");
    if ($row = $statStmt->fetch(PDO::FETCH_ASSOC)) {
        $stats['total_active_tokens'] = (int)$row['total_tokens'];
        $stats['students_with_tokens'] = (int)$row['student_users'];
        $stats['admins_with_tokens'] = (int)$row['admin_users'];
    }

    $curStmt = $pdo->prepare("
        SELECT COUNT(id) FROM user_device_tokens 
        WHERE user_id = :admin_id AND is_active = 1
    ");
    $curStmt->execute([':admin_id' => $adminId]);
    $stats['current_admin_tokens'] = (int)$curStmt->fetchColumn();
} catch (Throwable $e) {
    error_log("FCM stats query error: " . $e->getMessage());
}

$sendResult = null;
$message = "FCM diagnostics ready.";

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $input = Response::getJsonInput();
    $target = $input['target'] ?? 'SELF'; // 'SELF' or 'ALL_ADMINS'

    if (!$diagnostics['is_configured']) {
        Response::error(
            "Firebase Service Account is not configured. Place firebase_service_account.json in backend/config/ or set FIREBASE_SERVICE_ACCOUNT_JSON.",
            "FCM_NOT_CONFIGURED",
            400,
            ['diagnostics' => $diagnostics, 'stats' => $stats]
        );
    }

    $title = !empty($input['title']) ? trim((string)$input['title']) : "Quizora Admin Test";
    $body = !empty($input['body']) ? trim((string)$input['body']) : "Admin FCM test push sent at " . date('Y-m-d H:i:s');
    $payload = [
        'type' => 'TEST_NOTIFICATION',
        'category' => 'ANNOUNCEMENT',
        'channel_id' => 'quizora_general_notifications',
        'target_screen' => 'ADMIN_DASHBOARD',
        'timestamp' => (string)time()
    ];

    if ($target === 'ALL_ADMINS') {
        $sentCount = FcmSender::sendToAdmins($title, $body, $payload);
        $sendResult = [
            'target'     => 'ALL_ADMINS',
            'sent_count' => $sentCount,
            'success'    => ($sentCount > 0)
        ];
        $message = "Test push dispatched to active admin accounts ({$sentCount} devices).";
    } else {
        $sendResult = FcmSender::sendToUserDetailed($adminId, $title, $body, $payload);
        $message = "Test push dispatched to your registered device(s).";
    }
}

Response::success($message, [
    'admin_id' => $adminId,
    'fcm_configured' => $diagnostics['is_configured'],
    'service_account_source' => $diagnostics['source'],
    'firebase_project_id' => $diagnostics['project_id'],
    'client_email' => $diagnostics['client_email'],
    'outbound_connectivity' => $diagnostics['outbound_connectivity'],
    'stats' => $stats,
    'send_result' => $sendResult
]);
