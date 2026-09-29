<?php
/**
 * Student Notifications API
 * GET /api/student/notifications.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$student = RoleMiddleware::requireStudent();
$studentId = $student['id'];
$pdo = Database::getConnection();

// Synchronize any global broadcast notifications aimed at ALL or STUDENT
$syncStmt = $pdo->prepare("
    INSERT IGNORE INTO user_notifications (user_id, notification_id, is_read, created_at)
    SELECT :student_id, n.id, 0, n.created_at
    FROM notifications n
    WHERE n.target_role IN ('ALL', 'STUDENT')
");
$syncStmt->execute([':student_id' => $studentId]);

// Fetch user notifications
$stmt = $pdo->prepare("
    SELECT un.id as user_notification_id, un.is_read, un.read_at,
           n.id as notification_id, n.title, n.message, n.category, n.created_at
    FROM user_notifications un
    JOIN notifications n ON n.id = un.notification_id
    WHERE un.user_id = :student_id
    ORDER BY n.created_at DESC
");
$stmt->execute([':student_id' => $studentId]);
$notifications = $stmt->fetchAll();

Response::success("Notifications retrieved", ['notifications' => $notifications]);
