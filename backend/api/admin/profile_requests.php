<?php
/**
 * Admin Profile Change Requests API
 * GET /api/admin/profile_requests.php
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
    SELECT pcr.id, pcr.user_id, pcr.requested_changes, pcr.reason, pcr.status,
           pcr.admin_remarks, pcr.created_at, pcr.reviewed_at,
           u.first_name, u.last_name, u.email,
           c.class_name
    FROM profile_change_requests pcr
    JOIN users u ON u.id = pcr.user_id
    LEFT JOIN classes c ON c.id = u.class_id
";
$params = [];

if ($statusFilter && in_array($statusFilter, ['PENDING', 'APPROVED', 'REJECTED'], true)) {
    $query .= " WHERE pcr.status = :status";
    $params[':status'] = $statusFilter;
}

$query .= " ORDER BY pcr.created_at DESC";

$stmt = $pdo->prepare($query);
$stmt->execute($params);
$rows = $stmt->fetchAll();

$requests = array_map(function ($r) {
    return [
        'id'                => (int)$r['id'],
        'user_id'           => (int)$r['user_id'],
        'student_name'      => trim($r['first_name'] . ' ' . $r['last_name']),
        'student_email'     => $r['email'],
        'current_class'     => $r['class_name'] ?? 'N/A',
        'requested_changes' => json_decode($r['requested_changes'], true) ?: [],
        'reason'            => $r['reason'],
        'status'            => $r['status'],
        'admin_remarks'     => $r['admin_remarks'],
        'created_at'        => $r['created_at'],
        'reviewed_at'       => $r['reviewed_at']
    ];
}, $rows ?: []);

Response::success("Profile change requests retrieved", ['requests' => $requests]);
