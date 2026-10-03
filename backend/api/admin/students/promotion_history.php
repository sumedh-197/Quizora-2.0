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

$studentId = isset($_GET['student_id']) ? (int)$_GET['student_id'] : null;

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
