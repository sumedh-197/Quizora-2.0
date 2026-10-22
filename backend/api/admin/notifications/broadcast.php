<?php
/**
 * Admin Broadcast Notification & Announcements API
 * GET  /api/admin/notifications/broadcast.php -> List sent announcement history OR get details with ?id=
 * POST /api/admin/notifications/broadcast.php -> Broadcast announcement to students/classes
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../helpers/activity_logger.php';
require_once __DIR__ . '/../../../helpers/fcm_sender.php';

$admin = RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

// --- GET: List sent announcements history OR single announcement detail with recipient list ---
if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    $announcementId = isset($_GET['id']) ? (int)$_GET['id'] : (isset($_GET['notification_id']) ? (int)$_GET['notification_id'] : 0);

    // Detail view with actual recipients and read status
    if ($announcementId > 0) {
        try {
            $notifStmt = $pdo->prepare("
                SELECT id, title, message, category, target_role, created_at
                FROM notifications
                WHERE id = :id
                LIMIT 1
            ");
            $notifStmt->execute([':id' => $announcementId]);
            $notif = $notifStmt->fetch();

            if (!$notif) {
                Response::error("Announcement not found.", "NOT_FOUND", 404);
            }

            // Query verified recipients and actual read status from user_notifications
            $recipientsStmt = $pdo->prepare("
                SELECT un.id as recipient_entry_id, un.user_id, un.is_read, un.read_at, un.created_at as delivered_at,
                       u.first_name, u.middle_name, u.last_name, u.email, u.status as student_status,
                       c.class_name, c.academic_year
                FROM user_notifications un
                JOIN users u ON u.id = un.user_id
                LEFT JOIN classes c ON c.id = u.class_id
                WHERE un.notification_id = :id
                ORDER BY un.is_read DESC, u.first_name ASC, u.last_name ASC
            ");
            $recipientsStmt->execute([':id' => $announcementId]);
            $rawRecipients = $recipientsStmt->fetchAll();

            $recipientsList = [];
            $readCount = 0;
            foreach ($rawRecipients as $r) {
                $isRead = (int)$r['is_read'] === 1;
                if ($isRead) {
                    $readCount++;
                }

                $fullName = trim($r['first_name'] . ' ' . ($r['middle_name'] ? $r['middle_name'] . ' ' : '') . $r['last_name']);
                $recipientsList[] = [
                    'student_id'      => (int)$r['user_id'],
                    'student_name'    => $fullName,
                    'email'           => $r['email'],
                    'class_name'      => $r['class_name'] ?? 'Not Assigned',
                    'academic_year'   => $r['academic_year'] ?? 'N/A',
                    'status'          => $isRead ? 'Seen' : 'Delivered',
                    'is_read'         => $isRead,
                    'read_at'         => $r['read_at'],
                    'delivered_at'    => $r['delivered_at']
                ];
            }

            Response::success("Announcement details retrieved", [
                'announcement' => [
                    'id'               => (int)$notif['id'],
                    'title'            => $notif['title'],
                    'message'          => $notif['message'],
                    'category'         => $notif['category'],
                    'target_role'      => $notif['target_role'],
                    'recipients_count' => count($recipientsList),
                    'read_count'       => $readCount,
                    'created_at'       => $notif['created_at'],
                    'recipients'       => $recipientsList
                ]
            ]);
        } catch (Throwable $e) {
            error_log("Announcement detail query error: " . $e->getMessage());
            Response::error("Failed to load announcement details.", "ANNOUNCEMENT_DETAIL_FAILED", 500);
        }
    }

    // List view: safe against ONLY_FULL_GROUP_BY and missing columns
    try {
        $stmt = $pdo->prepare("
            SELECT n.id, n.title, n.message, n.category, n.target_role, n.created_at,
                   (SELECT COUNT(un.id) FROM user_notifications un WHERE un.notification_id = n.id) as recipients_count,
                   (SELECT COUNT(un.id) FROM user_notifications un WHERE un.notification_id = n.id AND un.is_read = 1) as read_count
            FROM notifications n
            WHERE n.category = 'ANNOUNCEMENT' 
               OR n.target_role IN ('STUDENT', 'ALL')
            ORDER BY n.id DESC
            LIMIT 100
        ");
        $stmt->execute();
        $list = $stmt->fetchAll();

        $announcements = array_map(function($row) {
            return [
                'id'               => (int)$row['id'],
                'title'            => $row['title'],
                'message'          => $row['message'],
                'content'          => $row['message'],
                'category'         => $row['category'],
                'target_role'      => $row['target_role'],
                'recipients_count' => (int)($row['recipients_count'] ?? 0),
                'read_count'       => (int)($row['read_count'] ?? 0),
                'created_at'       => $row['created_at']
            ];
        }, $list ?: []);

        Response::success("Announcement history retrieved", [
            'announcements' => $announcements,
            'notifications' => $announcements
        ]);
    } catch (Throwable $e) {
        error_log("Announcement history query error: " . $e->getMessage());
        // Fallback to simple notifications fetch if user_notifications table has issues
        try {
            $fallback = $pdo->query("
                SELECT id, title, message, category, target_role, created_at
                FROM notifications
                WHERE category = 'ANNOUNCEMENT' OR target_role IN ('STUDENT', 'ALL')
                ORDER BY id DESC
                LIMIT 100
            ");
            $fallbackList = $fallback ? $fallback->fetchAll() : [];
            $announcements = array_map(function($row) {
                return [
                    'id'               => (int)$row['id'],
                    'title'            => $row['title'],
                    'message'          => $row['message'],
                    'content'          => $row['message'],
                    'category'         => $row['category'],
                    'target_role'      => $row['target_role'],
                    'recipients_count' => 0,
                    'read_count'       => 0,
                    'created_at'       => $row['created_at']
                ];
            }, $fallbackList);

            Response::success("Announcement history retrieved", [
                'announcements' => $announcements,
                'notifications' => $announcements
            ]);
        } catch (Throwable $e2) {
            error_log("Announcement fallback failed: " . $e2->getMessage());
            Response::error("Failed to load announcement history.", "ANNOUNCEMENTS_FETCH_FAILED", 500);
        }
    }
}

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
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

// Check if notifications table has created_by_admin_id column
static $hasAdminCol = null;
if ($hasAdminCol === null) {
    try {
        $colCheck = $pdo->query("SHOW COLUMNS FROM notifications LIKE 'created_by_admin_id'");
        $hasAdminCol = ($colCheck && $colCheck->rowCount() > 0);
    } catch (Throwable $e) {
        $hasAdminCol = false;
    }
}

$pdo->beginTransaction();

try {
    $targetRoleFinal = (!empty($studentIds) || $groupId > 0 || $classId > 0) ? 'STUDENT' : $targetRole;

    if ($hasAdminCol) {
        $notifInsert = $pdo->prepare("
            INSERT INTO notifications (title, message, category, target_role, created_by_admin_id)
            VALUES (:title, :message, :category, :target_role, :admin_id)
        ");
        $notifInsert->execute([
            ':title'       => $title,
            ':message'     => $message,
            ':category'    => $category,
            ':target_role' => $targetRoleFinal,
            ':admin_id'    => $admin['id']
        ]);
    } else {
        $notifInsert = $pdo->prepare("
            INSERT INTO notifications (title, message, category, target_role)
            VALUES (:title, :message, :category, :target_role)
        ");
        $notifInsert->execute([
            ':title'       => $title,
            ':message'     => $message,
            ':category'    => $category,
            ':target_role' => $targetRoleFinal
        ]);
    }
    $notifId = (int)$pdo->lastInsertId();

    $recipientsCount = 0;

    if (!empty($studentIds)) {
        // Direct targeted delivery to active students only (excludes inactive students)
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
        // Targeted delivery to students of specified class (excludes inactive students)
        $classNotif = $pdo->prepare("
            INSERT IGNORE INTO user_notifications (user_id, notification_id, is_read)
            SELECT u.id, :nid, 0
            FROM users u
            WHERE u.class_id = :cid AND u.status = 'ACTIVE' AND u.role = 'STUDENT'
        ");
        $classNotif->execute([':nid' => $notifId, ':cid' => $classId]);
        $recipientsCount = $classNotif->rowCount();
    } elseif ($groupId > 0) {
        // Targeted delivery to members of selected student group (excludes inactive students)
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
        // Broadcast to all active users with target role (excludes inactive students)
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

    // Dispatch FCM push notifications to active devices
    FcmSender::sendToNotificationRecipients($notifId, $title, $message, $category, [
        'target_screen'   => 'announcements',
        'notification_id' => (string)$notifId
    ]);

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
