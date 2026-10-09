<?php
/**
 * Admin Central Requests API
 * GET /api/admin/requests.php
 *
 * Consolidates all institutional student requests:
 * 1. Profile Change Requests (from profile_change_requests table)
 * 2. Student Registration / Account Requests (from users table where role = 'STUDENT')
 *
 * Supported query filters:
 * - status: PENDING, APPROVED, REJECTED, ALL (default: PENDING)
 * - type: ALL, PROFILE_CHANGE, REGISTRATION (default: ALL)
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

$statusFilter = isset($_GET['status']) ? strtoupper(trim((string)$_GET['status'])) : 'PENDING';
$typeFilter   = isset($_GET['type'])   ? strtoupper(trim((string)$_GET['type']))   : 'ALL';

if (!in_array($statusFilter, ['PENDING', 'APPROVED', 'REJECTED', 'ALL'], true)) {
    $statusFilter = 'ALL';
}

$allRequests = [];

// 1. Fetch Profile Change Requests
if ($typeFilter === 'ALL' || $typeFilter === 'PROFILE_CHANGE') {
    $pcrSql = "
        SELECT pcr.id, pcr.user_id, pcr.requested_changes, pcr.reason, pcr.status,
               pcr.admin_remarks, pcr.created_at, pcr.reviewed_at,
               u.first_name, u.middle_name, u.last_name, u.email, u.mobile_number,
               c.class_name
        FROM profile_change_requests pcr
        JOIN users u ON u.id = pcr.user_id
        LEFT JOIN classes c ON c.id = u.class_id
    ";
    $pcrParams = [];
    if ($statusFilter !== 'ALL') {
        $pcrSql .= " WHERE pcr.status = :status";
        $pcrParams[':status'] = $statusFilter;
    }
    $pcrSql .= " ORDER BY pcr.created_at DESC";

    try {
        $stmt = $pdo->prepare($pcrSql);
        $stmt->execute($pcrParams);
        $pcrRows = $stmt->fetchAll();

        foreach ($pcrRows as $r) {
            $changes = json_decode($r['requested_changes'] ?? '{}', true) ?: [];
            $summaryParts = [];
            foreach ($changes as $k => $v) {
                $fieldLabel = ucwords(str_replace('_', ' ', (string)$k));
                $summaryParts[] = "{$fieldLabel}: {$v}";
            }
            $summary = !empty($summaryParts) ? implode(', ', $summaryParts) : "Profile details update requested";

            $fullName = trim($r['first_name'] . ' ' . ($r['middle_name'] ? $r['middle_name'] . ' ' : '') . $r['last_name']);

            $allRequests[] = [
                'id'                 => (int)$r['id'],
                'request_id'         => (int)$r['id'],
                'user_id'            => (int)$r['user_id'],
                'student_id'         => (int)$r['user_id'],
                'request_type'       => 'PROFILE_CHANGE',
                'request_type_label' => 'Profile Change',
                'student_name'       => $fullName,
                'student_email'      => $r['email'],
                'student_mobile'     => $r['mobile_number'],
                'current_class'      => $r['class_name'] ?? 'Not Assigned',
                'requested_changes'  => $changes,
                'summary'            => $summary,
                'reason'             => $r['reason'] ?: 'Student requested profile field update',
                'status'             => $r['status'],
                'admin_remarks'      => $r['admin_remarks'],
                'is_actionable'      => ($r['status'] === 'PENDING'),
                'created_at'         => $r['created_at'],
                'reviewed_at'        => $r['reviewed_at']
            ];
        }
    } catch (Throwable $e) {
        error_log("Failed to fetch profile requests: " . $e->getMessage());
    }
}

// 2. Fetch Student Account Registration Requests
if ($typeFilter === 'ALL' || $typeFilter === 'REGISTRATION') {
    $regSql = "
        SELECT u.id, u.first_name, u.middle_name, u.last_name, u.email, u.mobile_number,
               u.approval_status, u.rejection_reason, u.created_at, u.approved_at,
               c.class_name
        FROM users u
        LEFT JOIN classes c ON c.id = u.class_id
        WHERE u.role = 'STUDENT'
    ";
    $regParams = [];
    if ($statusFilter !== 'ALL') {
        $regSql .= " AND u.approval_status = :status";
        $regParams[':status'] = $statusFilter;
    }
    $regSql .= " ORDER BY u.created_at DESC";

    try {
        $stmt = $pdo->prepare($regSql);
        $stmt->execute($regParams);
        $regRows = $stmt->fetchAll();

        foreach ($regRows as $r) {
            $fullName = trim($r['first_name'] . ' ' . ($r['middle_name'] ? $r['middle_name'] . ' ' : '') . $r['last_name']);
            $className = $r['class_name'] ?? 'Unassigned Class';
            $summary = "Student registration for {$className}";

            $allRequests[] = [
                'id'                 => (int)$r['id'],
                'request_id'         => (int)$r['id'],
                'user_id'            => (int)$r['id'],
                'student_id'         => (int)$r['id'],
                'request_type'       => 'REGISTRATION',
                'request_type_label' => 'Registration',
                'student_name'       => $fullName,
                'student_email'      => $r['email'],
                'student_mobile'     => $r['mobile_number'],
                'current_class'      => $className,
                'requested_changes'  => [],
                'summary'            => $summary,
                'reason'             => "New student enrollment registration in {$className}",
                'status'             => $r['approval_status'],
                'admin_remarks'      => $r['rejection_reason'],
                'is_actionable'      => ($r['approval_status'] === 'PENDING'),
                'created_at'         => $r['created_at'],
                'reviewed_at'        => $r['approved_at']
            ];
        }
    } catch (Throwable $e) {
        error_log("Failed to fetch registration requests: " . $e->getMessage());
    }
}

// Sort all requests by created_at DESC
usort($allRequests, function ($a, $b) {
    return strcmp((string)($b['created_at'] ?? ''), (string)($a['created_at'] ?? ''));
});

// Calculate counter summary
$pendingCount = 0;
$approvedCount = 0;
$rejectedCount = 0;

foreach ($allRequests as $item) {
    if ($item['status'] === 'PENDING') $pendingCount++;
    else if ($item['status'] === 'APPROVED') $approvedCount++;
    else if ($item['status'] === 'REJECTED') $rejectedCount++;
}

Response::success("Student requests loaded successfully", [
    'requests' => $allRequests,
    'counts'   => [
        'pending'  => $pendingCount,
        'approved' => $approvedCount,
        'rejected' => $rejectedCount,
        'total'    => count($allRequests)
    ]
]);
