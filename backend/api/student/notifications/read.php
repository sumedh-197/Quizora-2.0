<?php
/**
 * Mark Notification Read API
 * POST /api/student/notifications/read.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$student = RoleMiddleware::requireStudent();
$studentId = $student['id'];
$input = Response::getJsonInput();

$pdo = Database::getConnection();

if (isset($input['notification_id'])) {
    $notifId = (int)$input['notification_id'];
    $stmt = $pdo->prepare("
        UPDATE user_notifications
        SET is_read = 1, read_at = NOW()
        WHERE user_id = :uid AND notification_id = :nid
    ");
    $stmt->execute([':uid' => $studentId, ':nid' => $notifId]);
} else {
    // Mark all as read
    $stmt = $pdo->prepare("
        UPDATE user_notifications
        SET is_read = 1, read_at = NOW()
        WHERE user_id = :uid AND is_read = 0
    ");
    $stmt->execute([':uid' => $studentId]);
}

Response::success("Notification(s) marked as read.");
