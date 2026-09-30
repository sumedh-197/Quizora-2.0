<?php
/**
 * Admin Notifications & Alerts API
 * GET /api/admin/notifications.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

// Synchronize any notifications aimed at ADMIN or ALL for this admin
$syncStmt = $pdo->prepare("
    INSERT IGNORE INTO user_notifications (user_id, notification_id, is_read, created_at)
    SELECT :admin_id, n.id, 0, n.created_at
    FROM notifications n
    WHERE n.target_role IN ('ALL', 'ADMIN')
");
$syncStmt->execute([':admin_id' => $admin['id']]);

// Metrics & alert counts
$pendingStudentsCount = (int)$pdo->query("SELECT COUNT(*) FROM users WHERE role = 'STUDENT' AND approval_status = 'PENDING'")->fetchColumn();
$pendingProfileRequestsCount = (int)$pdo->query("SELECT COUNT(*) FROM profile_change_requests WHERE status = 'PENDING'")->fetchColumn();
$unresolvedFeedbackCount = (int)$pdo->query("SELECT COUNT(*) FROM feedbacks WHERE status = 'NEW'")->fetchColumn();

// Fetch admin user notifications
$stmt = $pdo->prepare("
    SELECT un.id as user_notification_id, un.is_read, un.read_at,
           n.id as notification_id, n.title, n.message, n.category, n.created_at
    FROM user_notifications un
    JOIN notifications n ON n.id = un.notification_id
    WHERE un.user_id = :admin_id
    ORDER BY n.created_at DESC
    LIMIT 50
");
$stmt->execute([':admin_id' => $admin['id']]);
$notifications = $stmt->fetchAll();

Response::success("Admin notifications and alerts retrieved", [
    'pending_approvals_count'        => $pendingStudentsCount,
    'pending_profile_requests_count' => $pendingProfileRequestsCount,
    'unresolved_feedback_count'      => $unresolvedFeedbackCount,
    'notifications'                  => $notifications
]);
