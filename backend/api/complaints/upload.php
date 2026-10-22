<?php
/**
 * POST api/complaints/upload.php
 * Secure Image Attachment Upload for Support Complaints
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../config/database.php';

Response::init();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$currentUser = AuthMiddleware::authenticate();
$userId = (int)$currentUser['id'];
$userRole = (string)$currentUser['role'];

// Support complaint_id from POST, GET, or REQUEST (0 allows pre-upload for new ticket creation)
$complaintId = 0;
if (isset($_POST['complaint_id']) && is_numeric($_POST['complaint_id'])) {
    $complaintId = (int)$_POST['complaint_id'];
} elseif (isset($_GET['complaint_id']) && is_numeric($_GET['complaint_id'])) {
    $complaintId = (int)$_GET['complaint_id'];
} elseif (isset($_REQUEST['complaint_id']) && is_numeric($_REQUEST['complaint_id'])) {
    $complaintId = (int)$_REQUEST['complaint_id'];
}

$pdo = Database::getConnection();

// If complaint_id is provided (> 0), verify ticket ownership and active status
if ($complaintId > 0) {
    $stmt = $pdo->prepare("SELECT id, student_id, status FROM support_complaints WHERE id = :id LIMIT 1");
    $stmt->execute([':id' => $complaintId]);
    $complaint = $stmt->fetch(PDO::FETCH_ASSOC);

    if (!$complaint) {
        Response::error("Complaint not found.", "NOT_FOUND", 404);
    }

    if ($userRole !== 'ADMIN' && (int)$complaint['student_id'] !== $userId) {
        Response::error("Access denied. You do not own this complaint ticket.", "FORBIDDEN", 403);
    }

    $normalizedStatus = in_array($complaint['status'], ['PENDING', 'IN_REVIEW', 'OPEN'], true) ? 'OPEN' : $complaint['status'];
    if ($normalizedStatus !== 'OPEN') {
        Response::error("This complaint is {$normalizedStatus} and is read-only. Attachments cannot be added.", "COMPLAINT_READ_ONLY", 400);
    }
}

// Locate uploaded file from known form field names
$fileKey = null;
foreach (['image', 'attachment', 'file'] as $k) {
    if (isset($_FILES[$k]) && is_array($_FILES[$k]) && isset($_FILES[$k]['tmp_name']) && is_uploaded_file($_FILES[$k]['tmp_name'])) {
        $fileKey = $k;
        break;
    }
}

if (!$fileKey) {
    Response::error("No image file uploaded. Use multipart field 'image' or 'attachment'.", "MISSING_FILE", 422);
}

$file = $_FILES[$fileKey];

if ($file['error'] !== UPLOAD_ERR_OK) {
    Response::error("Upload failed with error code: " . $file['error'], "UPLOAD_ERROR", 400);
}

// 1. File Size Verification (Max 5MB)
$maxBytes = 5 * 1024 * 1024;
if ($file['size'] > $maxBytes) {
    Response::error("File size exceeds 5MB limit.", "FILE_TOO_LARGE", 422);
}

$tmpPath = (string)$file['tmp_name'];

// 2. MIME Type Verification with robust fallbacks
$mimeType = null;
if (function_exists('finfo_open')) {
    $finfo = @finfo_open(FILEINFO_MIME_TYPE);
    if ($finfo) {
        $mimeType = @finfo_file($finfo, $tmpPath);
        @finfo_close($finfo);
    }
}

if ((empty($mimeType) || !is_string($mimeType)) && function_exists('mime_content_type')) {
    $mimeType = @mime_content_type($tmpPath);
}

$imageInfo = @getimagesize($tmpPath);
if ($imageInfo !== false && !empty($imageInfo['mime'])) {
    if (empty($mimeType)) {
        $mimeType = $imageInfo['mime'];
    }
}

$allowedMimes = [
    'image/jpeg' => 'jpg',
    'image/jpg'  => 'jpg',
    'image/pjpeg' => 'jpg',
    'image/png'  => 'png',
    'image/x-png' => 'png',
    'image/webp' => 'webp'
];

if (!$mimeType || !isset($allowedMimes[strtolower((string)$mimeType)])) {
    Response::error("Invalid file format. Only JPEG, PNG, and WebP images are allowed.", "INVALID_FORMAT", 422);
}

// 3. Genuine Image Header / Magic Bytes Verification
if ($imageInfo === false || $imageInfo[0] <= 0 || $imageInfo[1] <= 0) {
    Response::error("Corrupted or invalid image contents.", "INVALID_IMAGE", 422);
}

$ext = $allowedMimes[strtolower((string)$mimeType)];

// 4. Secure Target Directory Creation & Script Execution Protection
$uploadDir = __DIR__ . '/../../uploads/complaints/';
if (!is_dir($uploadDir)) {
    @mkdir($uploadDir, 0755, true);
}

// Place security .htaccess in uploads directory to prevent executing scripts
$htaccessPath = __DIR__ . '/../../uploads/.htaccess';
if (!is_file($htaccessPath)) {
    @file_put_contents($htaccessPath, "<FilesMatch \"\\.(php|phtml|php3|php4|php5|phps|cgi|pl|sh)$\">\nOrder Deny,Allow\nDeny from all\n</FilesMatch>\nOptions -ExecCGI\n");
}

// 5. Unique, Nonce-based Filename
$randomHex = bin2hex(random_bytes(10));
$fileName = sprintf("cmp_%d_%d_%s.%s", $complaintId, time(), $randomHex, $ext);
$destination = $uploadDir . $fileName;

if (!move_uploaded_file($tmpPath, $destination)) {
    Response::error("Failed to store uploaded image on server.", "STORAGE_ERROR", 500);
}

// Construct Relative URL for backend and Android app
$relativeUrl = "uploads/complaints/" . $fileName;

Response::success("Image uploaded successfully", [
    'complaint_id'   => $complaintId,
    'attachment_url' => $relativeUrl,
    'file_name'      => $fileName,
    'mime_type'      => $mimeType,
    'size'           => $file['size']
], 201);
