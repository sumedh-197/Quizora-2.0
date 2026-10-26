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
    $pdo = Database::getConnection();

    // Check 1: Authoritative Database Message Thread Verification
    // If the file is recorded in any complaint message thread, the database record is 100% authoritative.
    $authStmt = $pdo->prepare("
        SELECT c.student_id
        FROM support_complaint_messages m
        JOIN support_complaints c ON c.id = m.complaint_id
        WHERE m.attachment_url LIKE :file_pattern
        LIMIT 1
    ");
    $authStmt->execute([
        ':file_pattern' => '%' . $file . '%'
    ]);
    $dbRecord = $authStmt->fetch(PDO::FETCH_ASSOC);

    if ($dbRecord) {
        if ((int)$dbRecord['student_id'] === $userId) {
            $isOwner = true;
        } else {
            // Explicit conflict: file is linked to another student's complaint in database.
            // Filename uploader ID CANNOT override database ownership.
            Response::error("Access denied. You do not have permission to view this attachment.", "FORBIDDEN", 403);
        }
    }

    // Check 2: Ticket Ownership Verification for uncommitted files referencing complaint_id > 0
    if (!$isOwner && count($parts) >= 4 && is_numeric($parts[1])) {
        $complaintIdPart = (int)$parts[1];
        if ($complaintIdPart > 0) {
            $ticketStmt = $pdo->prepare("SELECT student_id FROM support_complaints WHERE id = :id LIMIT 1");
            $ticketStmt->execute([':id' => $complaintIdPart]);
            $ticketRow = $ticketStmt->fetch(PDO::FETCH_ASSOC);
            if ($ticketRow) {
                if ((int)$ticketRow['student_id'] === $userId) {
                    $isOwner = true;
                } else {
                    Response::error("Access denied. You do not have permission to view this attachment.", "FORBIDDEN", 403);
                }
            }
        }
    }

    // Check 3: Pre-Upload Verification (complaint_id == 0, file not yet committed to DB)
    // Only valid for new tickets prior to creation where complaint_id is strictly 0
    if (!$isOwner && count($parts) >= 5 && is_numeric($parts[1]) && (int)$parts[1] === 0) {
        if (is_numeric($parts[2]) && (int)$parts[2] === $userId) {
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
