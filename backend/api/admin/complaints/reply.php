<?php
/**
 * POST api/admin/complaints/reply.php
 * Administrator reply to a student complaint and notification dispatch
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../config/database.php';
require_once __DIR__ . '/../../../helpers/fcm_sender.php';

Response::init();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$currentAdmin = RoleMiddleware::requireAdmin();
$adminId = (int)$currentAdmin['id'];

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

$stmt = $pdo->prepare("SELECT id, complaint_code, student_id, title, status FROM support_complaints WHERE id = :id LIMIT 1");
$stmt->execute([':id' => $complaintId]);
$complaint = $stmt->fetch(PDO::FETCH_ASSOC);

if (!$complaint) {
    Response::error("Complaint ticket not found.", "NOT_FOUND", 404);
}

$rawStatus = strtoupper(trim((string)($complaint['status'] ?? '')));
$isReadOnly = in_array($rawStatus, ['RESOLVED', 'CLOSED'], true);
if ($isReadOnly) {
    $statusLabel = $rawStatus !== '' ? $rawStatus : 'CLOSED';
    Response::error("This complaint is {$statusLabel} and is read-only. Further replies are disabled.", "COMPLAINT_READ_ONLY", 400);
}

$studentId = (int)$complaint['student_id'];
$complaintCode = (string)$complaint['complaint_code'];

try {
    $pdo->beginTransaction();

    // 1. Insert admin message into thread
    $msgStmt = $pdo->prepare("
        INSERT INTO support_complaint_messages
        (complaint_id, sender_id, sender_role, message, attachment_url, created_at)
        VALUES
        (:complaint_id, :sender_id, 'ADMIN', :message, :attachment_url, NOW())
    ");
    $msgStmt->execute([
        ':complaint_id' => $complaintId,
        ':sender_id' => $adminId,
        ':message' => $messageText,
        ':attachment_url' => $attachmentUrl
    ]);

    // 2. Preserve status and update timestamp
    $upStmt = $pdo->prepare("
        UPDATE support_complaints
        SET updated_at = NOW()
        WHERE id = :id
    ");
    $upStmt->execute([':id' => $complaintId]);

    // 3. Dispatch in-app student notification
    $notifTitle = "New Reply on Support Ticket: {$complaintCode}";
    $notifMsg = "Administrator replied: " . (mb_strlen($messageText) > 80 ? mb_substr($messageText, 0, 77) . '...' : $messageText);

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

    // Dispatch FCM push notification to the student
    FcmSender::sendToUser(
        $studentId,
        $notifTitle,
        $notifMsg,
        [
            'category'      => 'SUPPORT',
            'target_screen' => 'complaint_details',
            'complaint_id'  => (string)$complaintId,
            'channel_id'    => 'quizora_support_channel'
        ]
    );

    Response::success("Admin reply posted and student notified", [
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
    Response::error("Failed to post admin reply: " . $e->getMessage(), "DB_ERROR", 500);
}
