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
    SELECT cuh.id, cuh.student_id, cuh.old_academic_year, cuh.new_academic_year,
           cuh.remarks, cuh.promoted_at,
           u.first_name, u.last_name, u.email,
           old_c.class_name as old_class_name,
           new_c.class_name as new_class_name,
           admin.first_name as admin_first_name, admin.last_name as admin_last_name
    FROM class_upgrade_history cuh
    JOIN users u ON u.id = cuh.student_id
    LEFT JOIN classes old_c ON old_c.id = cuh.old_class_id
    JOIN classes new_c ON new_c.id = cuh.new_class_id
    JOIN users admin ON admin.id = cuh.promoted_by_admin_id
";

$params = [];
if ($studentId && $studentId > 0) {
    $sql .= " WHERE cuh.student_id = :sid";
    $params[':sid'] = $studentId;
}

$sql .= " ORDER BY cuh.promoted_at DESC LIMIT 100";

$stmt = $pdo->prepare($sql);
$stmt->execute($params);
$rows = $stmt->fetchAll();

$history = array_map(function ($r) {
    return [
        'id'                => (int)$r['id'],
        'student_id'        => (int)$r['student_id'],
        'student_name'      => trim($r['first_name'] . ' ' . $r['last_name']),
        'student_email'     => $r['email'],
        'old_class'         => $r['old_class_name'] ?? 'None',
        'old_academic_year' => $r['old_academic_year'],
        'new_class'         => $r['new_class_name'],
        'new_academic_year' => $r['new_academic_year'],
        'promoted_by'       => trim($r['admin_first_name'] . ' ' . $r['admin_last_name']),
        'remarks'           => $r['remarks'],
        'promoted_at'       => $r['promoted_at']
    ];
}, $rows ?: []);

Response::success("Promotion history retrieved", ['promotions' => $history]);
