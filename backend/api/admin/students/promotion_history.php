<?php
/**
 * Admin Student Promotion History API
 * GET /api/admin/students/promotion_history.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

$historyId = isset($_GET['id']) ? (int)$_GET['id'] : (isset($_GET['promotion_id']) ? (int)$_GET['promotion_id'] : 0);

if ($historyId > 0) {
    // 1. Fetch reference promotion record
    $refStmt = $pdo->prepare("
        SELECT cuh.id, cuh.old_class_id, cuh.new_class_id, cuh.old_academic_year, cuh.new_academic_year,
               cuh.remarks, cuh.promoted_at,
               old_c.class_name as old_class_name,
               new_c.class_name as new_class_name,
               admin.first_name as admin_first_name, admin.last_name as admin_last_name
        FROM class_upgrade_history cuh
        LEFT JOIN classes old_c ON old_c.id = cuh.old_class_id
        JOIN classes new_c ON new_c.id = cuh.new_class_id
        JOIN users admin ON admin.id = cuh.promoted_by_admin_id
        WHERE cuh.id = :id
        LIMIT 1
    ");
    $refStmt->execute([':id' => $historyId]);
    $ref = $refStmt->fetch();

    if (!$ref) {
        Response::error("Promotion record not found.", "NOT_FOUND", 404);
    }

    // 2. Fetch all students in this promotion batch
    $studentsStmt = $pdo->prepare("
        SELECT cuh.id as promotion_entry_id, cuh.promoted_at,
               u.id as student_id, u.first_name, u.middle_name, u.last_name, u.email,
               u.mobile_number, u.status, u.approval_status,
               old_c.class_name as old_class_name,
               new_c.class_name as new_class_name
        FROM class_upgrade_history cuh
        JOIN users u ON u.id = cuh.student_id
        LEFT JOIN classes old_c ON old_c.id = cuh.old_class_id
        JOIN classes new_c ON new_c.id = cuh.new_class_id
        WHERE (cuh.new_class_id = :new_class_id AND (cuh.old_class_id = :old_class_id OR (cuh.old_class_id IS NULL AND :old_class_id_is_null = 1))
               AND ABS(TIMESTAMPDIFF(SECOND, cuh.promoted_at, :promoted_at)) <= 120)
           OR cuh.id = :id
        ORDER BY u.first_name ASC, u.last_name ASC
    ");
    $oldClassId = $ref['old_class_id'] ? (int)$ref['old_class_id'] : 0;
    $studentsStmt->execute([
        ':new_class_id'         => (int)$ref['new_class_id'],
        ':old_class_id'         => $oldClassId,
        ':old_class_id_is_null' => $ref['old_class_id'] === null ? 1 : 0,
        ':promoted_at'          => $ref['promoted_at'],
        ':id'                   => $historyId
    ]);
    $studentRows = $studentsStmt->fetchAll();

    $students = array_map(function ($s) {
        $fullName = trim($s['first_name'] . ' ' . ($s['middle_name'] ? $s['middle_name'] . ' ' : '') . $s['last_name']);
        return [
            'id'             => (int)$s['student_id'],
            'student_id'     => (int)$s['student_id'],
            'name'           => $fullName,
            'full_name'      => $fullName,
            'email'          => $s['email'],
            'mobile_number'  => $s['mobile_number'],
            'status'         => $s['status'],
            'approval_status'=> $s['approval_status'],
            'previous_class' => $s['old_class_name'] ?? 'Initial Admission',
            'current_class'  => $s['new_class_name'],
            'promoted_at'    => $s['promoted_at']
        ];
    }, $studentRows ?: []);

    $oldClass = $ref['old_class_name'] ?? 'Initial Admission';
    $newClass = $ref['new_class_name'];
    $details = [
        'id'                 => (int)$ref['id'],
        'old_class'          => $oldClass,
        'from_class_name'    => $oldClass,
        'old_academic_year'  => $ref['old_academic_year'],
        'new_class'          => $newClass,
        'to_class_name'      => $newClass,
        'new_academic_year'  => $ref['new_academic_year'],
        'promoted_by'        => trim($ref['admin_first_name'] . ' ' . $ref['admin_last_name']),
        'remarks'            => $ref['remarks'],
        'session_note'       => $ref['remarks'],
        'promoted_at'        => $ref['promoted_at'],
        'student_count'      => count($students),
        'students'           => $students
    ];

    Response::success("Promotion details retrieved", ['promotion' => $details, 'students' => $students]);
}

$sql = "
    SELECT MIN(cuh.id) as id,
           cuh.old_class_id, cuh.new_class_id,
           cuh.old_academic_year, cuh.new_academic_year,
           cuh.remarks, cuh.promoted_at,
           old_c.class_name as old_class_name,
           new_c.class_name as new_class_name,
           admin.first_name as admin_first_name, admin.last_name as admin_last_name,
           COUNT(cuh.student_id) as student_count
    FROM class_upgrade_history cuh
    LEFT JOIN classes old_c ON old_c.id = cuh.old_class_id
    JOIN classes new_c ON new_c.id = cuh.new_class_id
    JOIN users admin ON admin.id = cuh.promoted_by_admin_id
";

$params = [];
if ($studentId && $studentId > 0) {
    $sql .= " WHERE cuh.student_id = :sid";
    $params[':sid'] = $studentId;
}

$sql .= " GROUP BY cuh.old_class_id, cuh.new_class_id, cuh.old_academic_year, cuh.new_academic_year, cuh.remarks, cuh.promoted_at, old_c.class_name, new_c.class_name, admin.first_name, admin.last_name";
$sql .= " ORDER BY cuh.promoted_at DESC LIMIT 100";

$stmt = $pdo->prepare($sql);
$stmt->execute($params);
$rows = $stmt->fetchAll();

$history = array_map(function ($r) {
    $oldClass = $r['old_class_name'] ?? 'Initial Admission';
    $newClass = $r['new_class_name'];
    return [
        'id'                 => (int)$r['id'],
        'student_id'         => 0,
        'student_name'       => '',
        'student_email'      => '',
        'old_class'          => $oldClass,
        'from_class_name'    => $oldClass,
        'old_academic_year'  => $r['old_academic_year'],
        'new_class'          => $newClass,
        'to_class_name'      => $newClass,
        'new_academic_year'  => $r['new_academic_year'],
        'promoted_by'        => trim($r['admin_first_name'] . ' ' . $r['admin_last_name']),
        'remarks'            => $r['remarks'],
        'note'               => $r['remarks'],
        'academic_year_note' => $r['remarks'],
        'promoted_at'        => $r['promoted_at'],
        'created_at'         => $r['promoted_at'],
        'student_count'      => (int)($r['student_count'] ?? 1)
    ];
}, $rows ?: []);

Response::success("Promotion history retrieved", [
    'promotions' => $history,
    'history'    => $history
]);
