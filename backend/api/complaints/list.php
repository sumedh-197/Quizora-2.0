<?php
/**
 * GET api/complaints/list.php
 * List current student's complaints with status filtering
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../config/database.php';

Response::init();

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$currentUser = RoleMiddleware::requireStudent();
$studentId = (int)$currentUser['id'];

$statusFilter = isset($_GET['status']) ? strtoupper(trim((string)$_GET['status'])) : 'ALL';
$search = isset($_GET['search']) ? trim((string)$_GET['search']) : '';

$pdo = Database::getConnection();

$sql = "
    SELECT c.id, c.complaint_code, c.category, c.title, c.description, c.status,
           c.created_at, c.updated_at, c.resolved_at,
           (SELECT COUNT(*) FROM support_complaint_messages m WHERE m.complaint_id = c.id) as message_count,
           t.title as test_title
    FROM support_complaints c
    LEFT JOIN tests t ON t.id = c.related_test_id
    WHERE c.student_id = :student_id
";
$params = [':student_id' => $studentId];

if ($statusFilter !== 'ALL' && in_array($statusFilter, ['PENDING', 'IN_REVIEW', 'RESOLVED', 'CLOSED'], true)) {
    $sql .= " AND c.status = :status";
    $params[':status'] = $statusFilter;
}

if (!empty($search)) {
    $sql .= " AND (c.complaint_code LIKE :search OR c.title LIKE :search OR c.description LIKE :search)";
    $params[':search'] = "%{$search}%";
}

$sql .= " ORDER BY c.updated_at DESC, c.id DESC";

$stmt = $pdo->prepare($sql);
$stmt->execute($params);
$complaints = $stmt->fetchAll(PDO::FETCH_ASSOC);

Response::success("Complaints retrieved successfully", [
    'complaints' => $complaints
]);
