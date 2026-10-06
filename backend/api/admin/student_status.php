<?php
/**
 * Admin Toggle Student Status API (ACTIVE / INACTIVE)
 * POST /api/admin/student_status.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';
require_once __DIR__ . '/../../helpers/pin_verifier.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$input = Response::getJsonInput();

$studentId = isset($input['student_id']) ? (int)$input['student_id'] : (isset($input['user_id']) ? (int)$input['user_id'] : 0);
if ($studentId <= 0) {
    Response::error("student_id or user_id is required.", "MISSING_STUDENT_ID", 422);
}
if (!isset($input['status'])) {
    Response::error("status is required.", "MISSING_STATUS", 422);
}
$status = strtoupper(trim((string)$input['status']));

if (!in_array($status, ['ACTIVE', 'INACTIVE'], true)) {
    Response::error("Status must be ACTIVE or INACTIVE.", "INVALID_STATUS", 422);
}

$pdo = Database::getConnection();

// Compulsory PIN verification when deactivating a student
if ($status === 'INACTIVE') {
    PinVerifier::verifyAdminPin($pdo, (int)$admin['id'], $input['pin'] ?? null, 'DEACTIVATE_STUDENT');
}

$stmt = $pdo->prepare("SELECT id, email FROM users WHERE id = :id AND role = 'STUDENT'");
$stmt->execute([':id' => $studentId]);
$student = $stmt->fetch();

if (!$student) {
    Response::error("Student record not found.", "STUDENT_NOT_FOUND", 404);
}

$updateStmt = $pdo->prepare("UPDATE users SET status = :status WHERE id = :id");
$updateStmt->execute([':status' => $status, ':id' => $studentId]);

// If deactivating, also revoke any existing sessions immediately
if ($status === 'INACTIVE') {
    $pdo->prepare("UPDATE user_sessions SET is_active = 0, revoked_at = NOW() WHERE user_id = :id AND is_active = 1")
        ->execute([':id' => $studentId]);
}

ActivityLogger::log($admin['id'], 'STUDENT_STATUS_CHANGED', 'USER', $studentId, [
    'new_status' => $status
]);

Response::success("Student status updated to {$status}.");
