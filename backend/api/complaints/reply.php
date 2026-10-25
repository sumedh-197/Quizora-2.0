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
Validator::requireFields($input, ['complaint_id']);

$complaintId = (int)$input['complaint_id'];
$messageText = isset($input['message']) ? trim((string)$input['message']) : '';
$attachmentUrls = Validator::validateAttachmentUrls($input);
$attachmentUrl = !empty($attachmentUrls) ? implode(',', $attachmentUrls) : null;

if (empty($messageText)) {
    if (!empty($attachmentUrls)) {
        $messageText = count($attachmentUrls) > 1 ? "Attached " . count($attachmentUrls) . " images" : "Attached image";
    } else {
        Response::error("Reply message cannot be empty.", "EMPTY_MESSAGE", 422);
    }
}

$pdo = Database::getConnection();

// Verify complaint ownership and status
$stmt = $pdo->prepare("SELECT id, student_id, status FROM support_complaints WHERE id = :id AND student_id = :student_id LIMIT 1");
$stmt->execute([':id' => $complaintId, ':student_id' => $studentId]);
$complaint = $stmt->fetch(PDO::FETCH_ASSOC);

if (!$complaint) {
    Response::error("Complaint ticket not found or access denied.", "NOT_FOUND", 404);
}

$rawStatus = strtoupper(trim((string)($complaint['status'] ?? '')));
$isReadOnly = in_array($rawStatus, ['RESOLVED', 'CLOSED'], true);
if ($isReadOnly) {
    $statusLabel = $rawStatus !== '' ? $rawStatus : 'CLOSED';
    Response::error("This complaint is {$statusLabel} and is read-only. New messages cannot be added.", "COMPLAINT_READ_ONLY", 400);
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

    // Update timestamp while preserving complaint status
    $upStmt = $pdo->prepare("UPDATE support_complaints SET updated_at = NOW() WHERE id = :id");
    $upStmt->execute([':id' => $complaintId]);

    $pdo->commit();

    Response::success("Reply added successfully", [
        'complaint_id' => $complaintId,
        'status' => $rawStatus !== '' ? $rawStatus : 'OPEN',
        'attachment_url' => $attachmentUrl,
        'attachment_urls' => $attachmentUrls,
        'created_at' => date('Y-m-d H:i:s')
    ]);

} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    Response::error("Failed to add reply: " . $e->getMessage(), "DB_ERROR", 500);
}
