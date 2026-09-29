<?php
/**
 * Admin Approve Student API
 * POST /api/admin/approve_student.php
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

$pdo = Database::getConnection();

// Verify user is a student
$stmt = $pdo->prepare("SELECT id, role, approval_status, email FROM users WHERE id = :id AND role = 'STUDENT'");
$stmt->execute([':id' => $studentId]);
$student = $stmt->fetch();

if (!$student) {
    Response::error("Student record not found.", "STUDENT_NOT_FOUND", 404);
}

$updateStmt = $pdo->prepare("
    UPDATE users
    SET approval_status = 'APPROVED',
        approved_by_admin_id = :admin_id,
        approved_at = NOW(),
        rejection_reason = NULL
    WHERE id = :id
");
$updateStmt->execute([
    ':admin_id' => $admin['id'],
    ':id'       => $studentId
]);

ActivityLogger::log($admin['id'], 'STUDENT_APPROVED', 'USER', $studentId, [
    'student_email' => $student['email']
]);

Response::success("Student account has been approved successfully.");
