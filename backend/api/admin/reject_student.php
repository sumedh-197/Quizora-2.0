<?php
/**
 * Admin Reject Student API
 * POST /api/admin/reject_student.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$input = Response::getJsonInput();

$studentId = isset($input['student_id']) ? (int)$input['student_id'] : (isset($input['user_id']) ? (int)$input['user_id'] : 0);
if ($studentId <= 0) {
    Response::error("student_id or user_id is required.", "MISSING_STUDENT_ID", 422);
}
$reason = isset($input['rejection_reason']) ? trim((string)$input['rejection_reason']) : (isset($input['reason']) ? trim((string)$input['reason']) : '');

if (strlen($reason) < 3) {
    Response::error("Please provide a valid rejection reason.", "INVALID_REASON", 422);
}

$pdo = Database::getConnection();

$stmt = $pdo->prepare("SELECT id, role, email FROM users WHERE id = :id AND role = 'STUDENT'");
$stmt->execute([':id' => $studentId]);
$student = $stmt->fetch();

if (!$student) {
    Response::error("Student record not found.", "STUDENT_NOT_FOUND", 404);
}

$updateStmt = $pdo->prepare("
    UPDATE users
    SET approval_status = 'REJECTED',
        rejection_reason = :reason,
        approved_by_admin_id = :admin_id,
        approved_at = NOW()
    WHERE id = :id
");
$updateStmt->execute([
    ':reason'   => $reason,
    ':admin_id' => $admin['id'],
    ':id'       => $studentId
]);

// Revoke any active sessions immediately upon rejection
$pdo->prepare("UPDATE user_sessions SET is_active = 0, revoked_at = NOW() WHERE user_id = :id AND is_active = 1")
    ->execute([':id' => $studentId]);

ActivityLogger::log($admin['id'], 'STUDENT_REJECTED', 'USER', $studentId, [
    'reason'        => $reason,
    'student_email' => $student['email']
]);

Response::success("Student registration has been rejected.");
