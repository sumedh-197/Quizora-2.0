<?php
/**
 * Student Profile Change Request API
 * GET  /api/student/profile_request.php -> List user's past requests
 * POST /api/student/profile_request.php -> Submit a profile change request for Admin approval
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

$student = RoleMiddleware::requireStudent();
$studentId = $student['id'];
$pdo = Database::getConnection();

if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    $stmt = $pdo->prepare("
        SELECT id, requested_changes, reason, status, admin_remarks, created_at, reviewed_at
        FROM profile_change_requests
        WHERE user_id = :uid
        ORDER BY created_at DESC
    ");
    $stmt->execute([':uid' => $studentId]);
    $requests = $stmt->fetchAll();

    $formatted = array_map(function ($r) {
        return [
            'id'                => (int)$r['id'],
            'requested_changes' => json_decode($r['requested_changes'], true) ?: [],
            'reason'            => $r['reason'],
            'status'            => $r['status'],
            'admin_remarks'     => $r['admin_remarks'],
            'created_at'        => $r['created_at'],
            'reviewed_at'       => $r['reviewed_at']
        ];
    }, $requests ?: []);

    Response::success("Profile change requests retrieved", ['requests' => $formatted]);
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $input = Response::getJsonInput();
    if (!isset($input['requested_changes']) && isset($input['target_class_id'])) {
        $input['requested_changes'] = ['class_id' => (int)$input['target_class_id']];
    }
    Validator::requireFields($input, ['requested_changes']);

    $changes = $input['requested_changes'];
    if (!is_array($changes) || empty($changes)) {
        Response::error("requested_changes must be a non-empty object.", "INVALID_CHANGES", 422);
    }

    // Only allow specific student fields to be requested
    $allowedKeys = ['first_name', 'middle_name', 'last_name', 'mobile_number', 'location', 'class_id'];
    $filteredChanges = [];
    foreach ($changes as $key => $val) {
        if (in_array($key, $allowedKeys, true) && $val !== null && trim((string)$val) !== '') {
            $filteredChanges[$key] = trim((string)$val);
        }
    }

    if (empty($filteredChanges)) {
        Response::error("No valid profile fields provided for change request.", "NO_FIELDS", 422);
    }

    // Validate class_id against real database records
    if (isset($filteredChanges['class_id'])) {
        $cid = (int)$filteredChanges['class_id'];
        $cStmt = $pdo->prepare("SELECT id FROM classes WHERE id = :id AND is_active = 1");
        $cStmt->execute([':id' => $cid]);
        if (!$cStmt->fetch()) {
            Response::error("The requested class is invalid or inactive.", "INVALID_CLASS", 422);
        }
        $filteredChanges['class_id'] = $cid;
    }

    // Check if there is already a PENDING request
    $pendingCheck = $pdo->prepare("SELECT id FROM profile_change_requests WHERE user_id = :uid AND status = 'PENDING'");
    $pendingCheck->execute([':uid' => $studentId]);
    if ($pendingCheck->fetch()) {
        Response::error("You already have a pending profile change request under review.", "PENDING_REQUEST_EXISTS", 409);
    }

    $reason = isset($input['reason']) ? trim((string)$input['reason']) : null;

    $insert = $pdo->prepare("
        INSERT INTO profile_change_requests (user_id, requested_changes, reason, status)
        VALUES (:uid, :changes, :reason, 'PENDING')
    ");
    $insert->execute([
        ':uid'     => $studentId,
        ':changes' => json_encode($filteredChanges),
        ':reason'  => $reason
    ]);

    $reqId = (int)$pdo->lastInsertId();

    ActivityLogger::log($studentId, 'PROFILE_CHANGE_REQUESTED', 'PROFILE_REQUEST', $reqId);

    Response::success("Profile change request submitted for administrator approval.", [
        'request_id' => $reqId
    ], 201);
}

Response::error("Method not allowed. Use GET or POST.", "METHOD_NOT_ALLOWED", 405);
