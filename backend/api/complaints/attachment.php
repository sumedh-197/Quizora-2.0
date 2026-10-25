<?php
/**
 * GET api/complaints/attachment.php
 * Secure Streaming Endpoint for Complaint Image Attachments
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

// 1. Authenticate user
$currentUser = AuthMiddleware::authenticate();
$userId = (int)$currentUser['id'];
$userRole = (string)$currentUser['role'];

// 2. Validate file parameter
$file = $_GET['file'] ?? '';
$file = basename(trim((string)$file)); // Prevent directory traversal

if (empty($file) || !preg_match('/^cmp_[0-9a-zA-Z_\-]+\.(jpg|jpeg|png|webp)$/i', $file)) {
    Response::error("Invalid attachment file requested.", "INVALID_FILE", 400);
}

// 3. Locate file on disk
$filePath = __DIR__ . '/../../uploads/complaints/' . $file;
if (!is_file($filePath)) {
    Response::error("Attachment not found.", "NOT_FOUND", 404);
}

// 4. Enforce authorization & ownership checks for non-admin users
if ($userRole !== 'ADMIN') {
    $isOwner = false;
    $parts = explode('_', $file);

    // Check 1: 5-part format cmp_{complaintId}_{uploaderUserId}_{timestamp}_{random}.{ext}
    if (count($parts) >= 5 && is_numeric($parts[2]) && (int)$parts[2] === $userId) {
        $isOwner = true;
    }

    // Check 2: Ticket ownership check from filename complaint_id part (e.g. cmp_{complaintId}_...)
    if (!$isOwner && count($parts) >= 4 && is_numeric($parts[1])) {
        $complaintIdPart = (int)$parts[1];
        if ($complaintIdPart > 0) {
            $pdo = Database::getConnection();
            $ticketStmt = $pdo->prepare("SELECT 1 FROM support_complaints WHERE id = :id AND student_id = :student_id LIMIT 1");
            $ticketStmt->execute([
                ':id'         => $complaintIdPart,
                ':student_id' => $userId
            ]);
            if ($ticketStmt->fetch()) {
                $isOwner = true;
            }
        }
    }

    // Check 3: Database message thread verification (handles admin attachments on student tickets, legacy filenames)
    if (!$isOwner) {
        $pdo = Database::getConnection();
        $authStmt = $pdo->prepare("
            SELECT 1
            FROM support_complaint_messages m
            JOIN support_complaints c ON c.id = m.complaint_id
            WHERE c.student_id = :student_id
              AND m.attachment_url LIKE :file_pattern
            LIMIT 1
        ");
        $authStmt->execute([
            ':student_id'   => $userId,
            ':file_pattern' => '%' . $file . '%'
        ]);
        if ($authStmt->fetch()) {
            $isOwner = true;
        }
    }

    if (!$isOwner) {
        Response::error("Access denied. You do not have permission to view this attachment.", "FORBIDDEN", 403);
    }
}

// 4. Determine MIME type
$ext = strtolower(pathinfo($filePath, PATHINFO_EXTENSION));
$mimeMap = [
    'jpg'  => 'image/jpeg',
    'jpeg' => 'image/jpeg',
    'png'  => 'image/png',
    'webp' => 'image/webp'
];
$mimeType = $mimeMap[$ext] ?? 'application/octet-stream';

// 5. Stream the image binary
header('Content-Type: ' . $mimeType);
header('Content-Length: ' . filesize($filePath));
header('Cache-Control: private, max-age=86400');
header('X-Content-Type-Options: nosniff');

readfile($filePath);
exit;
