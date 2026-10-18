<?php
/**
 * POST api/complaints/reply.php
 * Student reply to an active support complaint
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../config/database.php';

Response::init();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$currentUser = RoleMiddleware::requireStudent();
$studentId = (int)$currentUser['id'];

$input = Response::getJsonInput();
Validator::requireFields($input, ['complaint_id', 'message']);

$complaintId = (int)$input['complaint_id'];
$messageText = trim((string)$input['message']);
$attachmentUrl = !empty($input['attachment_url']) ? trim((string)$input['attachment_url']) : null;

if (empty($messageText)) {
    Response::error("Reply message cannot be empty.", "EMPTY_MESSAGE", 422);
}

$pdo = Database::getConnection();

// Verify complaint ownership and status
$stmt = $pdo->prepare("SELECT id, student_id, status FROM support_complaints WHERE id = :id LIMIT 1");
$stmt->execute([':id' => $complaintId]);
$complaint = $stmt->fetch(PDO::FETCH_ASSOC);

if (!$complaint) {
    Response::error("Complaint ticket not found.", "NOT_FOUND", 404);
}

if ((int)$complaint['student_id'] !== $studentId) {
    Response::error("Access denied. You do not own this complaint.", "FORBIDDEN", 403);
}

if ($complaint['status'] === 'CLOSED') {
    Response::error("This complaint has been closed and cannot accept further replies.", "TICKET_CLOSED", 400);
}

try {
    $pdo->beginTransaction();

    $msgStmt = $pdo->prepare("
        INSERT INTO support_complaint_messages
        (complaint_id, sender_id, sender_role, message, attachment_url, created_at)
        VALUES
        (:complaint_id, :sender_id, 'STUDENT', :message, :attachment_url, NOW())
    ");
    $msgStmt->execute([
        ':complaint_id' => $complaintId,
        ':sender_id' => $studentId,
        ':message' => $messageText,
        ':attachment_url' => $attachmentUrl
    ]);

    // If ticket was resolved, reopening on student reply
    $newStatus = $complaint['status'] === 'RESOLVED' ? 'IN_REVIEW' : $complaint['status'];
    $upStmt = $pdo->prepare("UPDATE support_complaints SET status = :status, updated_at = NOW() WHERE id = :id");
    $upStmt->execute([':status' => $newStatus, ':id' => $complaintId]);

    $pdo->commit();

    Response::success("Reply added successfully", [
        'complaint_id' => $complaintId,
        'status' => $newStatus,
        'created_at' => date('Y-m-d H:i:s')
    ]);

} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    Response::error("Failed to add reply: " . $e->getMessage(), "DB_ERROR", 500);
}
