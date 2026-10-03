<?php
/**
 * Admin Broadcast Notification & Announcements API
 * GET  /api/admin/notifications/broadcast.php -> List sent announcement history
 * POST /api/admin/notifications/broadcast.php -> Broadcast announcement to students/classes
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../helpers/activity_logger.php';

$admin = RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

// --- GET: List sent announcements history ---
if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    $stmt = $pdo->prepare("
        SELECT n.id, n.title, n.message, n.category, n.target_role, n.created_at,
               COUNT(un.id) as recipients_count,
               SUM(CASE WHEN un.is_read = 1 THEN 1 ELSE 0 END) as read_count
        FROM notifications n
        LEFT JOIN user_notifications un ON un.notification_id = n.id
        WHERE n.created_by_admin_id = :admin_id 
           OR n.category = 'ANNOUNCEMENT' 
           OR n.target_role IN ('STUDENT', 'ALL')
        GROUP BY n.id, n.title, n.message, n.category, n.target_role, n.created_at
        ORDER BY n.created_at DESC
        LIMIT 100
    ");
    $stmt->execute([':admin_id' => $admin['id']]);
    $list = $stmt->fetchAll();

    $announcements = array_map(function($row) {
        return [
            'id'               => (int)$row['id'],
            'title'            => $row['title'],
            'message'          => $row['message'],
            'content'          => $row['message'],
            'category'         => $row['category'],
            'target_role'      => $row['target_role'],
            'recipients_count' => (int)$row['recipients_count'],
            'read_count'       => (int)($row['read_count'] ?? 0),
            'created_at'       => $row['created_at']
        ];
    }, $list ?: []);

    Response::success("Announcement history retrieved", [
        'announcements' => $announcements,
        'notifications' => $announcements
    ]);
}

if ($_SERVER['REQUEST_METHOD'] !== 'POST' && $_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET or POST.", "METHOD_NOT_ALLOWED", 405);
}

$input = Response::getJsonInput();

$title = isset($input['title']) ? trim((string)$input['title']) : '';
$message = isset($input['message']) ? trim((string)$input['message']) : (isset($input['content']) ? trim((string)$input['content']) : '');

if (empty($title)) {
    Response::error("Announcement title is required.", "MISSING_TITLE", 422);
}
if (empty($message)) {
    Response::error("Message content is required.", "MISSING_MESSAGE", 422);
}

$category = isset($input['category']) ? strtoupper(trim((string)$input['category'])) : 'ANNOUNCEMENT';
$targetRole = isset($input['target_role']) ? strtoupper(trim((string)$input['target_role'])) : 'STUDENT';

// Specific targets supported:
// 1. student_ids (array of individual student IDs)
// 2. group_id (student_groups.id) or target_type = 'GROUP'
// 3. class_id or target_type = 'CLASS'
// 4. all students / target_role broadcast
$studentIds = isset($input['student_ids']) && is_array($input['student_ids'])
    ? array_unique(array_filter(array_map('intval', $input['student_ids']), fn($id) => $id > 0))
    : [];

if (isset($input['student_id']) && (int)$input['student_id'] > 0) {
    $studentIds[] = (int)$input['student_id'];
    $studentIds = array_unique($studentIds);
}

$groupId = 0;
if (isset($input['group_id']) && (int)$input['group_id'] > 0) {
    $groupId = (int)$input['group_id'];
} elseif (isset($input['target_type']) && strtoupper((string)$input['target_type']) === 'GROUP' && !empty($input['target_id'])) {
    $groupId = (int)$input['target_id'];
}

$classId = 0;
if (isset($input['class_id']) && (int)$input['class_id'] > 0) {
    $classId = (int)$input['class_id'];
} elseif (isset($input['target_type']) && strtoupper((string)$input['target_type']) === 'CLASS' && !empty($input['target_id'])) {
    $classId = (int)$input['target_id'];
}

$validCategories = ['TEST', 'RESULT', 'ACCOUNT', 'ANNOUNCEMENT', 'SYSTEM'];
if (!in_array($category, $validCategories, true)) {
    $category = 'ANNOUNCEMENT';
}

// Check if group exists if group_id passed
if ($groupId > 0) {
    $gCheck = $pdo->prepare("SELECT id, group_name FROM student_groups WHERE id = :id");
    $gCheck->execute([':id' => $groupId]);
    if (!$gCheck->fetch()) {
        Response::error("Student group not found.", "GROUP_NOT_FOUND", 404);
    }
}

// Check if class exists if class_id passed
if ($classId > 0) {
    $cCheck = $pdo->prepare("SELECT id, class_name FROM classes WHERE id = :id");
    $cCheck->execute([':id' => $classId]);
    if (!$cCheck->fetch()) {
        Response::error("Class not found.", "CLASS_NOT_FOUND", 404);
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
        ':target_role' => (!empty($studentIds) || $groupId > 0 || $classId > 0) ? 'STUDENT' : $targetRole,
        ':admin_id'    => $admin['id']
    ]);
    $notifId = (int)$pdo->lastInsertId();

    $recipientsCount = 0;

        // Direct targeted delivery to active students only
        $userNotif = $pdo->prepare("
            INSERT IGNORE INTO user_notifications (user_id, notification_id, is_read)
            SELECT id, :nid, 0
            FROM users
            WHERE id = :uid AND status = 'ACTIVE'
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
        'class_id'         => $classId > 0 ? $classId : null,
        'group_id'         => $groupId > 0 ? $groupId : null,
        'target_role'      => $targetRole
    ]);

    Response::success("Announcement broadcasted successfully to {$recipientsCount} recipient(s).", [
        'notification_id'  => $notifId,
        'announcement_id'  => $notifId,
        'recipients_count' => $recipientsCount
    ], 201);
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Notification broadcast error: " . $e->getMessage());
    Response::error("Failed to broadcast announcement.", "BROADCAST_FAILED", 500);
}
