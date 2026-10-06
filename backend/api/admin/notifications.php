<?php
/**
 * Admin Notifications & Administrative Alerts API
 * GET /api/admin/notifications.php
 *
 * Provides institutional administration alerts:
 * - Pending student approval counter
 * - Pending profile update request counter
 * - Administrative alerts and system notification log
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

// 1. Pending approvals count
$appStmt = $pdo->prepare("SELECT COUNT(id) FROM users WHERE role = 'STUDENT' AND approval_status = 'PENDING'");
$appStmt->execute();
$pendingApprovals = (int)$appStmt->fetchColumn();

// 2. Pending profile change requests count
$profStmt = $pdo->prepare("SELECT COUNT(id) FROM profile_change_requests WHERE status = 'PENDING'");
$profStmt->execute();
$pendingProfileRequests = (int)$profStmt->fetchColumn();

// 3. Pending feedback count
$feedStmt = $pdo->prepare("SELECT COUNT(id) FROM feedbacks WHERE status = 'PENDING'");
$feedStmt->execute();
$pendingFeedback = (int)$feedStmt->fetchColumn();

// 4. Administrative operational alerts (strictly separated from student announcements)
$notifStmt = $pdo->prepare("
    SELECT id, title, message, category, target_role, created_at
    FROM notifications
    WHERE (target_role = 'ADMIN' OR category IN ('SYSTEM', 'ACCOUNT'))
      AND category != 'ANNOUNCEMENT'
    ORDER BY id DESC
    LIMIT 50
");
$notifStmt->execute();
$notifications = $notifStmt->fetchAll();

$formatted = [];
foreach ($notifications as $n) {
    $formatted[] = [
        'id'          => (int)$n['id'],
        'title'       => $n['title'],
        'message'     => $n['message'],
        'content'     => $n['message'],
        'category'    => $n['category'] ?: 'SYSTEM',
        'target_role' => $n['target_role'],
        'created_at'  => $n['created_at']
    ];
}

Response::success("Admin notifications loaded successfully.", [
    'pending_approvals_count'        => $pendingApprovals,
    'pending_profile_requests_count' => $pendingProfileRequests,
    'pending_feedback_count'         => $pendingFeedback,
    'notifications'                  => $formatted
]);
