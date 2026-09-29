<?php
/**
 * Admin Test Assignments API
 * GET /api/admin/tests/assignments.php?test_id={id}
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

RoleMiddleware::requireAdmin();
$testId = isset($_GET['test_id']) ? (int)$_GET['test_id'] : 0;

if ($testId <= 0) {
    Response::error("Valid test_id parameter is required.", "INVALID_TEST_ID", 400);
}

$pdo = Database::getConnection();

$stmt = $pdo->prepare("
    SELECT COALESCE(ta.id, 0) as assignment_id, 
           COALESCE(ta.assignment_source, 'DIRECT') as assignment_source, 
           ta.source_group_id, 
           COALESCE(ta.assigned_at, att.created_at) as assigned_at,
           u.id as student_id, u.first_name, u.middle_name, u.last_name, u.email, u.mobile_number,
           c.class_name,
           g.group_name as source_group_name,
           att.id as attempt_id, 
           COALESCE(att.status, 'NOT_ATTEMPTED') as attempt_status, 
           att.score, att.percentage, att.submission_time
    FROM (
        SELECT student_id, test_id FROM test_assignments WHERE test_id = :tid1
        UNION
        SELECT student_id, test_id FROM test_attempts WHERE test_id = :tid2
    ) all_assigned
    JOIN users u ON u.id = all_assigned.student_id
    LEFT JOIN test_assignments ta ON ta.test_id = all_assigned.test_id AND ta.student_id = all_assigned.student_id
    LEFT JOIN classes c ON c.id = u.class_id
    LEFT JOIN student_groups g ON g.id = ta.source_group_id
    LEFT JOIN test_attempts att ON att.test_id = all_assigned.test_id AND att.student_id = all_assigned.student_id
    ORDER BY u.first_name ASC
");
$stmt->execute([':tid1' => $testId, ':tid2' => $testId]);
$assignments = $stmt->fetchAll();

Response::success("Test assignments retrieved", ['assignments' => $assignments]);
