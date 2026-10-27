<?php
/**
 * Admin Assign Test to Students API
 * POST /api/admin/tests/assign.php
 *
 * Supports assigning by individual student IDs or whole class ID.
 * Automatically restricts assignment to APPROVED and ACTIVE students.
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

Validator::requireFields($input, ['test_id']);
$testId = (int)$input['test_id'];

$studentIds = isset($input['student_ids']) && is_array($input['student_ids'])
    ? array_map('intval', $input['student_ids'])
    : [];
if (empty($studentIds) && isset($input['student_id']) && (int)$input['student_id'] > 0) {
    $studentIds = [(int)$input['student_id']];
}
$classId = isset($input['class_id']) ? (int)$input['class_id'] : 0;
if ($classId <= 0 && !empty($input['assigned_classes']) && is_array($input['assigned_classes'])) {
    $classId = (int)$input['assigned_classes'][0];
}
$groupId = isset($input['group_id']) ? (int)$input['group_id'] : 0;
if ($groupId <= 0 && !empty($input['assigned_groups']) && is_array($input['assigned_groups'])) {
    $groupId = (int)$input['assigned_groups'][0];
}

if (empty($studentIds) && $classId <= 0 && $groupId <= 0) {
    Response::error("Please provide student_ids, class_id, or group_id.", "MISSING_TARGETS", 422);
}

$pdo = Database::getConnection();

// Verify test exists and status
$testStmt = $pdo->prepare("SELECT id, title, status, start_time, end_time FROM tests WHERE id = :id");
$testStmt->execute([':id' => $testId]);
$test = $testStmt->fetch();

if (!$test) {
    Response::error("Test not found.", "TEST_NOT_FOUND", 404);
}

// CRITICAL REQUIREMENT:
// Allow modifications only before test becomes live. Once live, assignment membership is locked.
$now = date('Y-m-d H:i:s');
if ($test['status'] !== 'DRAFT') {
    Response::error("Cannot modify assignments of a {$test['status']} test. Student assignments can only be configured while test is in DRAFT.", "ASSIGNMENT_LOCKED", 403);
}

// Prohibit assignment modification once any student has started
$attCheck = $pdo->prepare("SELECT COUNT(id) FROM test_attempts WHERE test_id = :id");
$attCheck->execute([':id' => $testId]);
if ((int)$attCheck->fetchColumn() > 0) {
    Response::error("Cannot alter assignments: Test already has student attempts.", "TEST_ATTEMPTS_EXIST", 403);
}

$action = isset($input['action']) ? strtoupper(trim((string)$input['action'])) : 'ASSIGN';

// Safe unassign functionality: removes from test_assignments, strictly preserving user accounts and test_attempts
if ($action === 'UNASSIGN' || $action === 'REMOVE') {
    $pdo->beginTransaction();
    try {
        $removedCount = 0;
        if (!empty($studentIds)) {
            $inClause = implode(',', array_fill(0, count($studentIds), '?'));
            $deleteSql = "DELETE FROM test_assignments WHERE test_id = ? AND student_id IN (" . $inClause . ")";
            $delStmt = $pdo->prepare($deleteSql);
            $delStmt->execute(array_merge([$testId], $studentIds));
            $removedCount += $delStmt->rowCount();
        } elseif ($classId > 0) {
            $delStmt = $pdo->prepare("
                DELETE ta FROM test_assignments ta
                JOIN users u ON u.id = ta.student_id
                WHERE ta.test_id = :test_id AND u.class_id = :class_id
            ");
            $delStmt->execute([':test_id' => $testId, ':class_id' => $classId]);
            $removedCount += $delStmt->rowCount();
        } elseif ($groupId > 0) {
            $delStmt = $pdo->prepare("
                DELETE ta FROM test_assignments ta
                JOIN student_group_members sgm ON sgm.student_id = ta.student_id
                WHERE ta.test_id = :test_id AND sgm.group_id = :group_id
            ");
            $delStmt->execute([':test_id' => $testId, ':group_id' => $groupId]);
            $removedCount += $delStmt->rowCount();
        }

        $pdo->commit();

        ActivityLogger::log($admin['id'], 'TEST_UNASSIGNED', 'TEST', $testId, [
            'removed_count' => $removedCount
        ]);

        Response::success("Student(s) safely unassigned from assessment.", [
            'test_id'       => $testId,
            'removed_count' => $removedCount
        ]);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) {
            $pdo->rollBack();
        }
        error_log("Unassign test error: " . $e->getMessage());
        Response::error("Failed to unassign student(s).", "UNASSIGN_FAILED", 500);
    }
}

if ($groupId > 0) {
    $gCheck = $pdo->prepare("SELECT id, group_name FROM student_groups WHERE id = :gid AND status = 'ACTIVE'");
    $gCheck->execute([':gid' => $groupId]);
    if (!$gCheck->fetch()) {
        Response::error("Student group not found or inactive.", "INVALID_GROUP", 422);
    }
}

if ($classId > 0) {
    $cCheck = $pdo->prepare("SELECT id FROM classes WHERE id = :cid AND is_active = 1");
    $cCheck->execute([':cid' => $classId]);
    if (!$cCheck->fetch()) {
        Response::error("Class not found or inactive.", "INVALID_CLASS", 422);
    }
}

$pdo->beginTransaction();

try {
    $assignedCount = 0;

    // Assign by group
    if ($groupId > 0) {
        $groupAssign = $pdo->prepare("
            INSERT IGNORE INTO test_assignments (test_id, student_id, assignment_source, source_group_id, assigned_by_admin_id)
            SELECT :test_id, sgm.student_id, 'GROUP', :group_id, :admin_id
            FROM student_group_members sgm
            JOIN users u ON u.id = sgm.student_id
            WHERE sgm.group_id = :group_id_filter
              AND u.role = 'STUDENT'
              AND u.approval_status = 'APPROVED'
              AND u.status = 'ACTIVE'
        ");
        $groupAssign->execute([
            ':test_id'         => $testId,
            ':group_id'        => $groupId,
            ':admin_id'        => $admin['id'],
            ':group_id_filter' => $groupId
        ]);
        $assignedCount += $groupAssign->rowCount();
    }

    // Assign by class
    if ($classId > 0) {
        $classAssign = $pdo->prepare("
            INSERT IGNORE INTO test_assignments (test_id, student_id, assignment_source, assigned_by_admin_id)
            SELECT :test_id, id, 'CLASS', :admin_id
            FROM users
            WHERE class_id = :class_id
              AND role = 'STUDENT'
              AND approval_status = 'APPROVED'
              AND status = 'ACTIVE'
        ");
        $classAssign->execute([
            ':test_id'  => $testId,
            ':admin_id' => $admin['id'],
            ':class_id' => $classId
        ]);
        $assignedCount += $classAssign->rowCount();
    }

    // Assign individual students
    if (!empty($studentIds)) {
        $indivAssign = $pdo->prepare("
            INSERT IGNORE INTO test_assignments (test_id, student_id, assignment_source, assigned_by_admin_id)
            SELECT :test_id, id, 'INDIVIDUAL', :admin_id
            FROM users
            WHERE id = :student_id
              AND role = 'STUDENT'
              AND approval_status = 'APPROVED'
              AND status = 'ACTIVE'
        ");
        foreach ($studentIds as $sid) {
            $indivAssign->execute([
                ':test_id'    => $testId,
                ':student_id' => $sid,
                ':admin_id'   => $admin['id']
            ]);
            $assignedCount += $indivAssign->rowCount();
        }
    }

    $pdo->commit();

    ActivityLogger::log($admin['id'], 'TEST_ASSIGNED', 'TEST', $testId, [
        'newly_assigned_count' => $assignedCount,
        'class_id'             => $classId > 0 ? $classId : null
    ]);

    Response::success("Test assignments processed successfully.", [
        'test_id'        => $testId,
        'newly_assigned' => $assignedCount
    ]);
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Assign test error: " . $e->getMessage());
    Response::error("Failed to assign test.", "ASSIGN_FAILED", 500);
}
