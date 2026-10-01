<?php
/**
 * Admin Broadcast Notification API
 * POST /api/admin/notifications/broadcast.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$input = Response::getJsonInput();

if (empty($input['message']) && !empty($input['content'])) {
    $input['message'] = $input['content'];
}

Validator::requireFields($input, ['title', 'message']);

$title = trim((string)$input['title']);
$message = trim((string)$input['message']);
$category = isset($input['category']) ? strtoupper(trim((string)$input['category'])) : 'ANNOUNCEMENT';
$targetRole = isset($input['target_role']) ? strtoupper(trim((string)$input['target_role'])) : 'STUDENT';

// Specific targets supported:
// 1. student_ids (array of individual student IDs)
// 2. group_id (student_groups.id)
// 3. all students / target_role broadcast
$studentIds = isset($input['student_ids']) && is_array($input['student_ids'])
    ? array_unique(array_filter(array_map('intval', $input['student_ids']), fn($id) => $id > 0))
    : [];

if (isset($input['student_id']) && (int)$input['student_id'] > 0) {
    $studentIds[] = (int)$input['student_id'];
    $studentIds = array_unique($studentIds);
}

$groupId = isset($input['group_id']) ? (int)$input['group_id'] : 0;
$classId = isset($input['class_id']) ? (int)$input['class_id'] : 0;

$validCategories = ['TEST', 'RESULT', 'ACCOUNT', 'ANNOUNCEMENT', 'SYSTEM'];
if (!in_array($category, $validCategories, true)) {
    $category = 'ANNOUNCEMENT';
}

$pdo = Database::getConnection();

// Check if group exists if group_id passed
if ($groupId > 0) {
    $gCheck = $pdo->prepare("SELECT id, group_name FROM student_groups WHERE id = :id");
    $gCheck->execute([':id' => $groupId]);
    if (!$gCheck->fetch()) {
        Response::error("Student group not found.", "GROUP_NOT_FOUND", 404);
    }
}

$pdo->beginTransaction();

try {
    $notifInsert = $pdo->prepare("
        INSERT INTO notifications (title, message, category, target_role, created_by_admin_id)
        VALUES (:title, :message, :category, :target_role, :admin_id)
    ");
    $notifInsert->execute([
        ':title'       => $title,
        ':message'     => $message,
        ':category'    => $category,
        ':target_role' => (!empty($studentIds) || $groupId > 0) ? 'STUDENT' : $targetRole,
        ':admin_id'    => $admin['id']
    ]);
    $notifId = (int)$pdo->lastInsertId();

    $recipientsCount = 0;

    if (!empty($studentIds)) {
        // Direct targeted delivery to specific students
        $userNotif = $pdo->prepare("
            INSERT IGNORE INTO user_notifications (user_id, notification_id, is_read)
            VALUES (:uid, :nid, 0)
        ");
        foreach ($studentIds as $sid) {
            $userNotif->execute([':uid' => $sid, ':nid' => $notifId]);
            $recipientsCount += $userNotif->rowCount();
        }
    } elseif ($classId > 0) {
        // Targeted delivery to students of specified class
        $classNotif = $pdo->prepare("
            INSERT IGNORE INTO user_notifications (user_id, notification_id, is_read)
            SELECT u.id, :nid, 0
            FROM users u
            WHERE u.class_id = :cid AND u.status = 'ACTIVE' AND u.role = 'STUDENT'
        ");
        $classNotif->execute([':nid' => $notifId, ':cid' => $classId]);
        $recipientsCount = $classNotif->rowCount();
    } elseif ($groupId > 0) {
        // Targeted delivery to members of selected student group
        $groupNotif = $pdo->prepare("
            INSERT IGNORE INTO user_notifications (user_id, notification_id, is_read)
            SELECT sgm.student_id, :nid, 0
            FROM student_group_members sgm
            JOIN users u ON u.id = sgm.student_id
            WHERE sgm.group_id = :gid AND u.status = 'ACTIVE'
        ");
        $groupNotif->execute([':nid' => $notifId, ':gid' => $groupId]);
        $recipientsCount = $groupNotif->rowCount();
    } else {
        // Broadcast to all active users with target role
        $roleFilter = ($targetRole === 'ALL') ? "role IN ('STUDENT', 'ADMIN')" : "role = :role";
        $broadcast = $pdo->prepare("
            INSERT IGNORE INTO user_notifications (user_id, notification_id, is_read)
            SELECT id, :nid, 0
            FROM users
            WHERE {$roleFilter} AND status = 'ACTIVE'
        ");
        $bParams = [':nid' => $notifId];
        if ($targetRole !== 'ALL') {
            $bParams[':role'] = $targetRole;
        }
        $broadcast->execute($bParams);
        $recipientsCount = $broadcast->rowCount();
    }

    $pdo->commit();

    ActivityLogger::log($admin['id'], 'NOTIFICATION_BROADCAST', 'NOTIFICATION', $notifId, [
        'title'            => $title,
        'recipients_count' => $recipientsCount,
        'group_id'         => $groupId > 0 ? $groupId : null,
        'target_role'      => $targetRole
    ]);

    Response::success("Notification broadcasted successfully to {$recipientsCount} recipient(s).", [
        'notification_id'  => $notifId,
        'recipients_count' => $recipientsCount
    ], 201);
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Notification broadcast error: " . $e->getMessage());
    Response::error("Failed to broadcast notification.", "BROADCAST_FAILED", 500);
}
