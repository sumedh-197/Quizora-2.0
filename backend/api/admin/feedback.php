<?php
/**
 * Admin Feedback List API
 * GET /api/admin/feedback.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

$statusFilter = isset($_GET['status']) ? strtoupper(trim((string)$_GET['status'])) : null;

$query = "
    SELECT f.id, f.category, f.rating, f.message, f.status, f.admin_reply,
           f.created_at, f.resolved_at,
           u.id as student_id, u.first_name, u.last_name, u.email,
           c.class_name
    FROM feedbacks f
    JOIN users u ON u.id = f.student_id
    LEFT JOIN classes c ON c.id = u.class_id
";
$params = [];

if ($statusFilter && in_array($statusFilter, ['NEW', 'REVIEWED', 'RESOLVED'], true)) {
    $query .= " WHERE f.status = :status";
    $params[':status'] = $statusFilter;
}

$query .= " ORDER BY f.created_at DESC";

$stmt = $pdo->prepare($query);
$stmt->execute($params);
$feedbacks = $stmt->fetchAll();

Response::success("Feedback list retrieved", ['feedbacks' => $feedbacks]);
