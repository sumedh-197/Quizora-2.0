<?php
/**
 * Admin Student Group Members Management API
 * POST /api/admin/groups/members.php
 *
 * Adds or removes students from an existing student group.
 * Allows selecting students from ANY class.
 * Action: 'ADD' or 'REMOVE'
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    $admin = RoleMiddleware::requireAdmin();
    $groupId = isset($_GET['group_id']) ? (int)$_GET['group_id'] : 0;
    if ($groupId <= 0) {
        Response::error("Valid group_id is required.", "INVALID_GROUP_ID", 400);
    }

    $pdo = Database::getConnection();
    $stmt = $pdo->prepare("
        SELECT u.id, u.id as student_id, u.first_name, u.middle_name, u.last_name, u.email,
               u.mobile_number, u.location, u.is_email_verified, u.approval_status,
               u.status, u.created_at,
               c.id as class_id, c.class_name, sgm.created_at as joined_at
        FROM student_group_members sgm
        JOIN users u ON u.id = sgm.student_id
        LEFT JOIN classes c ON c.id = u.class_id
        WHERE sgm.group_id = :gid
        ORDER BY u.first_name ASC, u.last_name ASC
    ");
    $stmt->execute([':gid' => $groupId]);
    $members = $stmt->fetchAll();

    $formattedMembers = array_map(function($s) {
        return [
            'id'                => (int)$s['id'],
            'student_id'        => (int)$s['student_id'],
            'first_name'        => $s['first_name'],
            'middle_name'       => $s['middle_name'],
            'last_name'         => $s['last_name'],
            'full_name'         => trim($s['first_name'] . ' ' . ($s['middle_name'] ? $s['middle_name'] . ' ' : '') . $s['last_name']),
            'email'             => $s['email'],
            'mobile_number'     => $s['mobile_number'],
            'location'          => $s['location'],
            'is_email_verified' => (int)$s['is_email_verified'] === 1,
            'approval_status'   => $s['approval_status'],
            'status'            => $s['status'],
            'class_id'          => $s['class_id'] ? (int)$s['class_id'] : null,
            'class_name'        => $s['class_name'] ?? 'Not Assigned',
            'joined_at'         => $s['joined_at']
        ];
    }, $members ?: []);

    Response::success("Group members retrieved successfully.", [
        'group_id' => $groupId,
        'members'  => $formattedMembers,
        'students' => $formattedMembers,
        'total'    => count($formattedMembers)
    ]);
}

if ($_SERVER['REQUEST_METHOD'] !== 'POST' && $_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET or POST.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$input = Response::getJsonInput();

Validator::requireFields($input, ['group_id', 'student_ids']);

$groupId = (int)$input['group_id'];
$action = isset($input['action']) ? strtoupper(trim((string)$input['action'])) : 'ADD'; // 'ADD', 'REMOVE', or 'SET'
$studentIds = isset($input['student_ids']) && is_array($input['student_ids']) ? $input['student_ids'] : [];

if (!in_array($action, ['ADD', 'REMOVE', 'SET', 'SYNC', 'REPLACE'], true)) {
    Response::error("Action must be ADD, REMOVE, or SET.", "INVALID_ACTION", 422);
}

if ($action !== 'SET' && $action !== 'SYNC' && $action !== 'REPLACE') {
    if (!is_array($studentIds) || empty($studentIds)) {
        Response::error("student_ids must be a non-empty array of user IDs.", "INVALID_STUDENTS", 422);
    }
}

$sanitizedStudentIds = array_unique(array_filter(array_map('intval', $studentIds), fn($id) => $id > 0));
if (($action !== 'SET' && $action !== 'SYNC' && $action !== 'REPLACE') && empty($sanitizedStudentIds)) {
    Response::error("No valid student IDs provided.", "NO_STUDENTS", 422);
}

$pdo = Database::getConnection();

// Check group exists
$groupStmt = $pdo->prepare("SELECT id, group_name FROM student_groups WHERE id = :id");
$groupStmt->execute([':id' => $groupId]);
$group = $groupStmt->fetch();

if (!$group) {
    Response::error("Student group not found.", "GROUP_NOT_FOUND", 404);
}

$pdo->beginTransaction();

try {
    $affectedCount = 0;

    if ($action === 'SET' || $action === 'SYNC' || $action === 'REPLACE') {
        $curStmt = $pdo->prepare("SELECT student_id FROM student_group_members WHERE group_id = :gid");
        $curStmt->execute([':gid' => $groupId]);
        $currentMembers = $curStmt->fetchAll(PDO::FETCH_COLUMN);
        $currentMembers = array_map('intval', $currentMembers ?: []);

        $toRemove = array_diff($currentMembers, $sanitizedStudentIds);
        $toAdd = array_diff($sanitizedStudentIds, $currentMembers);

        if (!empty($toRemove)) {
            $inClause = implode(',', array_map('intval', $toRemove));
            $pdo->exec("DELETE FROM student_group_members WHERE group_id = $groupId AND student_id IN ($inClause)");
            $affectedCount += count($toRemove);
        }

        if (!empty($toAdd)) {
            $insert = $pdo->prepare("
                INSERT IGNORE INTO student_group_members (group_id, student_id, added_by_admin_id)
                SELECT :gid, u.id, :aid
                FROM users u
                WHERE u.id = :sid AND u.role = 'STUDENT' AND u.status = 'ACTIVE' AND u.approval_status = 'APPROVED'
            ");
            foreach ($toAdd as $sid) {
                $insert->execute([
                    ':gid' => $groupId,
                    ':sid' => $sid,
                    ':aid' => $admin['id']
                ]);
                $affectedCount += $insert->rowCount();
            }
        }
    } elseif ($action === 'ADD') {
        $insert = $pdo->prepare("
            INSERT IGNORE INTO student_group_members (group_id, student_id, added_by_admin_id)
            SELECT :gid, u.id, :aid
            FROM users u
            WHERE u.id = :sid AND u.role = 'STUDENT' AND u.status = 'ACTIVE' AND u.approval_status = 'APPROVED'
        ");
        foreach ($sanitizedStudentIds as $sid) {
            $insert->execute([
                ':gid' => $groupId,
                ':sid' => $sid,
                ':aid' => $admin['id']
            ]);
            $affectedCount += $insert->rowCount();
        }
    } else {
        $delete = $pdo->prepare("
            DELETE FROM student_group_members
            WHERE group_id = :gid AND student_id = :sid
        ");
        foreach ($sanitizedStudentIds as $sid) {
            $delete->execute([
                ':gid' => $groupId,
                ':sid' => $sid
            ]);
            $affectedCount += $delete->rowCount();
        }
    }

    $pdo->commit();

    ActivityLogger::log($admin['id'], "GROUP_MEMBERS_{$action}", 'GROUP', $groupId, [
        'group_name'     => $group['group_name'],
        'affected_count' => $affectedCount,
        'student_ids'    => $sanitizedStudentIds
    ]);

    Response::success("Group members successfully updated ({$action}ed {$affectedCount} student(s)).", [
        'group_id'       => $groupId,
        'action'         => $action,
        'affected_count' => $affectedCount
    ]);
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Group members update failed: " . $e->getMessage());
    Response::error("Failed to update group members.", "UPDATE_FAILED", 500);
}
