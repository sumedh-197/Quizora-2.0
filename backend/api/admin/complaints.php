<?php
/**
 * GET api/admin/complaints.php
 * List complaints for administrators with filtering and search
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

$currentAdmin = RoleMiddleware::requireAdmin();

$statusFilter = isset($_GET['status']) ? strtoupper(trim((string)$_GET['status'])) : 'ALL';
$categoryFilter = isset($_GET['category']) ? strtoupper(trim((string)$_GET['category'])) : 'ALL';
$search = isset($_GET['search']) ? trim((string)$_GET['search']) : '';

$pdo = Database::getConnection();

$sql = "
    SELECT c.id, c.complaint_code, c.category, c.title, c.description, c.status,
           c.created_at, c.updated_at, c.resolved_at,
           u.first_name as student_first_name, u.last_name as student_last_name, u.email as student_email,
           cl.class_name,
           t.title as test_title,
           (SELECT COUNT(*) FROM support_complaint_messages m WHERE m.complaint_id = c.id) as message_count
    FROM support_complaints c
    JOIN users u ON u.id = c.student_id
    LEFT JOIN classes cl ON cl.id = u.class_id
    LEFT JOIN tests t ON t.id = c.related_test_id
    WHERE 1=1
";
$params = [];

if ($statusFilter !== 'ALL' && in_array($statusFilter, ['PENDING', 'IN_REVIEW', 'RESOLVED', 'CLOSED'], true)) {
    $sql .= " AND c.status = :status";
    $params[':status'] = $statusFilter;
}

if ($categoryFilter !== 'ALL') {
    $sql .= " AND c.category = :category";
    $params[':category'] = $categoryFilter;
}

if (!empty($search)) {
    $sql .= " AND (c.complaint_code LIKE :search OR c.title LIKE :search OR u.first_name LIKE :search OR u.last_name LIKE :search OR u.email LIKE :search)";
    $params[':search'] = "%{$search}%";
}

$sql .= " ORDER BY CASE WHEN c.status = 'PENDING' THEN 1 WHEN c.status = 'IN_REVIEW' THEN 2 ELSE 3 END, c.updated_at DESC";

$stmt = $pdo->prepare($sql);
$stmt->execute($params);
$complaints = $stmt->fetchAll(PDO::FETCH_ASSOC);

// Summary counts
$countStmt = $pdo->query("
    SELECT
        COUNT(*) as total_count,
        SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END) as pending_count,
        SUM(CASE WHEN status = 'IN_REVIEW' THEN 1 ELSE 0 END) as in_review_count,
        SUM(CASE WHEN status = 'RESOLVED' THEN 1 ELSE 0 END) as resolved_count
    FROM support_complaints
");
$counts = $countStmt->fetch(PDO::FETCH_ASSOC);

Response::success("Complaints retrieved successfully", [
    'complaints' => $complaints,
    'counts' => [
        'total' => (int)($counts['total_count'] ?? 0),
        'pending' => (int)($counts['pending_count'] ?? 0),
        'in_review' => (int)($counts['in_review_count'] ?? 0),
        'resolved' => (int)($counts['resolved_count'] ?? 0)
    ]
]);
