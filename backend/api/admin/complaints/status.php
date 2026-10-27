<?php
/**
 * POST api/admin/complaints/status.php
 * Administrator updates complaint status (resolve, reopen, close)
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../config/database.php';

Response::init();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$currentAdmin = RoleMiddleware::requireAdmin();
$adminId = (int)$currentAdmin['id'];

$input = Response::getJsonInput();
Validator::requireFields($input, ['complaint_id', 'status']);

$complaintId = (int)$input['complaint_id'];
$status = strtoupper(trim((string)$input['status']));
$notes = isset($input['resolution_notes']) ? trim((string)$input['resolution_notes']) : null;

$allowedStatuses = ['OPEN', 'PENDING', 'IN_REVIEW', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'];
if (!in_array($status, $allowedStatuses, true)) {
    Response::error("Invalid complaint status. Allowed: OPEN, RESOLVED, CLOSED.", "INVALID_STATUS", 422);
}
if ($status === 'PENDING' || $status === 'IN_REVIEW' || $status === 'IN_PROGRESS') {
    $status = 'OPEN';
}

$pdo = Database::getConnection();

$stmt = $pdo->prepare("SELECT id, complaint_code, student_id, title FROM support_complaints WHERE id = :id LIMIT 1");
$stmt->execute([':id' => $complaintId]);
$complaint = $stmt->fetch(PDO::FETCH_ASSOC);

if (!$complaint) {
    Response::error("Complaint ticket not found.", "NOT_FOUND", 404);
}

$studentId = (int)$complaint['student_id'];
$complaintCode = (string)$complaint['complaint_code'];

try {
    $pdo->beginTransaction();

    $resolvedAt = ($status === 'RESOLVED' || $status === 'CLOSED') ? date('Y-m-d H:i:s') : null;
    $resolvedBy = ($status === 'RESOLVED' || $status === 'CLOSED') ? $adminId : null;

    $upStmt = $pdo->prepare("
        UPDATE support_complaints
        SET status = :status,
            resolution_notes = COALESCE(:notes, resolution_notes),
            resolved_by_admin_id = :admin_id,
            resolved_at = :resolved_at,
            updated_at = NOW()
        WHERE id = :id
    ");
    $upStmt->execute([
        ':status' => $status,
        ':notes' => $notes,
        ':admin_id' => $resolvedBy,
        ':resolved_at' => $resolvedAt,
        ':id' => $complaintId
    ]);

    // Dispatch status change notification to student
    $notifTitle = "Ticket {$complaintCode} Updated: {$status}";
    $notifMsg = "Your support ticket status has been changed to {$status}." . (!empty($notes) ? " Note: {$notes}" : "");

    $notifStmt = $pdo->prepare("
        INSERT INTO notifications (title, message, category, target_role, created_by_admin_id, created_at)
        VALUES (:title, :message, 'ACCOUNT', 'STUDENT', :admin_id, NOW())
    ");
    $notifStmt->execute([
        ':title' => $notifTitle,
        ':message' => $notifMsg,
        ':admin_id' => $adminId
    ]);
    $notifId = (int)$pdo->lastInsertId();

    $userNotifStmt = $pdo->prepare("
        INSERT INTO user_notifications (user_id, notification_id, is_read, created_at)
        VALUES (:user_id, :notif_id, 0, NOW())
    ");
    $userNotifStmt->execute([
        ':user_id' => $studentId,
        ':notif_id' => $notifId
    ]);

    $pdo->commit();

    Response::success("Complaint status updated successfully", [
        'complaint_id' => $complaintId,
        'status' => $status,
        'resolved_at' => $resolvedAt
    ]);

} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    Response::error("Failed to update status: " . $e->getMessage(), "DB_ERROR", 500);
}
