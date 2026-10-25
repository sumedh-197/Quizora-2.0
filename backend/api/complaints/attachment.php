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
