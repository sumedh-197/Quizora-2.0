<?php
/**
 * Admin Students List API
 * GET /api/admin/students.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

// Account status filter: ALL, ACTIVE, INACTIVE (Requested directory filters)
$statusFilter = isset($_GET['status']) ? strtoupper(trim((string)$_GET['status'])) : 'ALL';
$approvalFilter = isset($_GET['approval_status']) ? strtoupper(trim((string)$_GET['approval_status'])) : null;
$classFilter = isset($_GET['class_id']) ? (int)$_GET['class_id'] : null;
$search = isset($_GET['search']) ? trim((string)$_GET['search']) : null;
$sortBy = isset($_GET['sort_by']) ? strtolower(trim((string)$_GET['sort_by'])) : 'created_at';
$order = (isset($_GET['order']) && strtoupper(trim((string)$_GET['order'])) === 'ASC') ? 'ASC' : 'DESC';

$query = "
    SELECT u.id, u.first_name, u.middle_name, u.last_name, u.email,
           u.mobile_number, u.location, u.is_email_verified, u.approval_status,
           u.rejection_reason, u.status, u.created_at, u.approved_at,
           c.id as class_id, c.class_name, c.academic_year
    FROM users u
    LEFT JOIN classes c ON c.id = u.class_id
    WHERE u.role = 'STUDENT'
";
$params = [];

// Account status filter: ALL (no filter), ACTIVE, INACTIVE
if ($statusFilter === 'ACTIVE' || $statusFilter === 'INACTIVE') {
    $query .= " AND u.status = :status";
    $params[':status'] = $statusFilter;
}

// Approval status filter (does NOT replace account status)
if ($approvalFilter && in_array($approvalFilter, ['PENDING', 'APPROVED', 'REJECTED'], true)) {
    $query .= " AND u.approval_status = :approval_status";
    $params[':approval_status'] = $approvalFilter;
}

if ($classFilter && $classFilter > 0) {
    $query .= " AND u.class_id = :class_id";
    $params[':class_id'] = $classFilter;
}

if ($search !== null && $search !== '') {
    $query .= " AND CONCAT_WS(' ', u.first_name, u.middle_name, u.last_name, u.email, u.mobile_number, u.location, c.class_name) LIKE :search";
    $params[':search'] = '%' . $search . '%';
}

$sortMap = [
    'name'       => 'u.first_name ' . $order . ', u.last_name ' . $order,
    'email'      => 'u.email ' . $order,
    'status'     => 'u.status ' . $order,
    'class'      => 'c.class_name ' . $order,
    'created_at' => 'u.created_at ' . $order
];
$query .= " ORDER BY " . ($sortMap[$sortBy] ?? $sortMap['created_at']) . " LIMIT 500";

try {
    $stmt = $pdo->prepare($query);
    $stmt->execute($params);
    $students = $stmt->fetchAll();

    $formattedStudents = array_map(function ($s) {
        return [
            'id'                => (int)$s['id'],
            'first_name'        => $s['first_name'],
            'middle_name'       => $s['middle_name'],
            'last_name'         => $s['last_name'],
            'full_name'         => trim($s['first_name'] . ' ' . ($s['middle_name'] ? $s['middle_name'] . ' ' : '') . $s['last_name']),
            'email'             => $s['email'],
            'mobile_number'     => $s['mobile_number'],
            'location'          => $s['location'],
            'is_email_verified' => (int)$s['is_email_verified'] === 1,
            'approval_status'   => $s['approval_status'],
            'rejection_reason'  => $s['rejection_reason'],
            'status'            => $s['status'], // ACTIVE or INACTIVE
            'class_id'          => $s['class_id'] ? (int)$s['class_id'] : null,
            'class_name'        => $s['class_name'] ?? 'Not Assigned',
            'academic_year'     => $s['academic_year'] ?? 'N/A',
            'created_at'        => $s['created_at'],
            'approved_at'       => $s['approved_at']
        ];
    }, $students ?: []);

    Response::success("Students list retrieved", ['students' => $formattedStudents]);
} catch (Throwable $e) {
    error_log("Admin students query failed: " . $e->getMessage());
    Response::error("Unable to load students at this time. Please retry.", "STUDENTS_FETCH_FAILED", 500);
}
