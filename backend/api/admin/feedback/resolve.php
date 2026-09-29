<?php
/**
 * Admin Resolve Feedback API
 * POST /api/admin/feedback/resolve.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$input = Response::getJsonInput();

Validator::requireFields($input, ['feedback_id']);
$feedbackId = (int)$input['feedback_id'];
$adminReply = isset($input['admin_reply']) ? trim((string)$input['admin_reply']) : null;
$status = isset($input['status']) ? strtoupper(trim((string)$input['status'])) : 'RESOLVED';

if (!in_array($status, ['REVIEWED', 'RESOLVED'], true)) {
    $status = 'RESOLVED';
}

$pdo = Database::getConnection();

$stmt = $pdo->prepare("SELECT id, student_id FROM feedbacks WHERE id = :id");
$stmt->execute([':id' => $feedbackId]);
$feedback = $stmt->fetch();

if (!$feedback) {
    Response::error("Feedback not found.", "FEEDBACK_NOT_FOUND", 404);
}

$updateStmt = $pdo->prepare("
    UPDATE feedbacks
    SET status = :status,
        admin_reply = :reply,
        resolved_by_admin_id = :admin_id,
        resolved_at = NOW()
    WHERE id = :id
");
$updateStmt->execute([
    ':status'   => $status,
    ':reply'    => $adminReply,
    ':admin_id' => $admin['id'],
    ':id'       => $feedbackId
]);

ActivityLogger::log($admin['id'], 'FEEDBACK_RESOLVED', 'FEEDBACK', $feedbackId);

Response::success("Feedback marked as {$status}.");
