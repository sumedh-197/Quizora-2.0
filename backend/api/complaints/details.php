<?php
/**
 * GET api/complaints/details.php
 * Retrieve single complaint ticket with conversation thread
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../config/database.php';

Response::init();

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$currentUser = AuthMiddleware::authenticate();
$currentUserId = (int)$currentUser['id'];
$currentUserRole = (string)$currentUser['role'];

$complaintId = isset($_GET['id']) ? (int)$_GET['id'] : 0;
if ($complaintId <= 0) {
    Response::error("Invalid or missing complaint ID.", "INVALID_ID", 400);
}

$pdo = Database::getConnection();

if ($currentUserRole !== 'ADMIN') {
    $stmt = $pdo->prepare("
        SELECT c.*,
               u.first_name as student_first_name, u.last_name as student_last_name, u.email as student_email,
               t.title as test_title,
               adm.first_name as admin_first_name, adm.last_name as admin_last_name
        FROM support_complaints c
        JOIN users u ON u.id = c.student_id
        LEFT JOIN tests t ON t.id = c.related_test_id
        LEFT JOIN users adm ON adm.id = c.resolved_by_admin_id
        WHERE c.id = :id AND c.student_id = :student_id
        LIMIT 1
    ");
    $stmt->execute([':id' => $complaintId, ':student_id' => $currentUserId]);
} else {
    $stmt = $pdo->prepare("
        SELECT c.*,
               u.first_name as student_first_name, u.last_name as student_last_name, u.email as student_email,
               t.title as test_title,
               adm.first_name as admin_first_name, adm.last_name as admin_last_name
        FROM support_complaints c
        JOIN users u ON u.id = c.student_id
        LEFT JOIN tests t ON t.id = c.related_test_id
        LEFT JOIN users adm ON adm.id = c.resolved_by_admin_id
        WHERE c.id = :id
        LIMIT 1
    ");
    $stmt->execute([':id' => $complaintId]);
}
$complaint = $stmt->fetch(PDO::FETCH_ASSOC);

if (!$complaint) {
    Response::error("Complaint ticket not found or access denied.", "NOT_FOUND", 404);
}

$rawStatus = strtoupper(trim((string)($complaint['status'] ?? '')));
if ($rawStatus === 'RESOLVED') {
    $complaint['status'] = 'RESOLVED';
} elseif ($rawStatus === 'CLOSED') {
    $complaint['status'] = 'CLOSED';
} else {
    $complaint['status'] = 'OPEN';
}

// Fetch thread messages
$msgStmt = $pdo->prepare("
    SELECT m.id, m.complaint_id, m.sender_id, m.sender_role, m.message, m.attachment_url, m.created_at,
           u.first_name as sender_first_name, u.last_name as sender_last_name
    FROM support_complaint_messages m
    JOIN users u ON u.id = m.sender_id
    WHERE m.complaint_id = :id
    ORDER BY m.created_at ASC, m.id ASC
");
$msgStmt->execute([':id' => $complaintId]);
$messages = $msgStmt->fetchAll(PDO::FETCH_ASSOC);

foreach ($messages as &$msg) {
    $rawUrl = $msg['attachment_url'] ?? null;
    $urls = [];
    if (!empty($rawUrl)) {
        $parts = explode(',', (string)$rawUrl);
        foreach ($parts as $p) {
            $pt = trim($p);
            if ($pt !== '') {
                $urls[] = $pt;
            }
        }
    }
    $msg['attachment_urls'] = $urls;
}
unset($msg);

Response::success("Complaint details retrieved successfully", [
    'complaint' => $complaint,
    'messages' => $messages
]);
