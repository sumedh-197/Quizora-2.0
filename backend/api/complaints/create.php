<?php
/**
 * POST api/complaints/create.php
 * Create a new verified support complaint ticket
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

// Student authentication required
$currentUser = RoleMiddleware::requireStudent();
$studentId = (int)$currentUser['id'];

$input = Response::getJsonInput();
if (empty($input['title']) && !empty($input['subject'])) {
    $input['title'] = $input['subject'];
}
Validator::requireFields($input, ['category', 'title', 'description']);

$categoryRaw = strtoupper(trim((string)$input['category']));
$catMap = [
    'EXAMINATION' => 'ASSESSMENT',
    'EXAM'        => 'ASSESSMENT',
    'TEST'        => 'ASSESSMENT',
    'ACCOUNT'     => 'ACCOUNT_PROFILE',
    'PROFILE'     => 'ACCOUNT_PROFILE',
    'TECH'        => 'TECHNICAL',
    'RESULT'      => 'RESULTS',
    'AUTH'        => 'LOGIN_OTP',
    'LOGIN'       => 'LOGIN_OTP',
    'OTP'         => 'LOGIN_OTP'
];
$category = $catMap[$categoryRaw] ?? $categoryRaw;
$allowedCategories = ['LOGIN_OTP', 'ASSESSMENT', 'RESULTS', 'ACCOUNT_PROFILE', 'TECHNICAL', 'OTHER'];
if (!in_array($category, $allowedCategories, true)) {
    $category = 'OTHER';
}

$title = trim((string)$input['title']);
$description = trim((string)$input['description']);
$relatedTestId = !empty($input['related_test_id']) ? (int)$input['related_test_id'] : null;
$relatedArticleKey = !empty($input['related_article_key']) ? trim((string)$input['related_article_key']) : null;
$attachmentUrls = Validator::validateAttachmentUrls($input);
$attachmentUrl = !empty($attachmentUrls) ? implode(',', $attachmentUrls) : null;

if (mb_strlen($title) < 4 || mb_strlen($title) > 200) {
    Response::error("Title must be between 4 and 200 characters.", "INVALID_TITLE", 422);
}

if (mb_strlen($description) < 10) {
    Response::error("Please provide a detailed description (at least 10 characters).", "INVALID_DESCRIPTION", 422);
}

$pdo = Database::getConnection();

// Duplicate submission protection: prevent identical tickets within 60 seconds
$dupStmt = $pdo->prepare("
    SELECT id FROM support_complaints 
    WHERE student_id = :student_id 
      AND title = :title 
      AND created_at > DATE_SUB(NOW(), INTERVAL 60 SECOND)
    LIMIT 1
");
$dupStmt->execute([':student_id' => $studentId, ':title' => $title]);
if ($dupStmt->fetch()) {
    Response::error("Duplicate complaint detected. Please wait a minute before submitting again.", "DUPLICATE_SUBMISSION", 429);
}

try {
    $pdo->beginTransaction();

    // Generate unique complaint code: CMP-YYYY-XXXX
    $year = date('Y');
    $randomSuffix = strtoupper(bin2hex(random_bytes(2)));
    $complaintCode = "CMP-{$year}-{$randomSuffix}";

    $stmt = $pdo->prepare("
        INSERT INTO support_complaints
        (complaint_code, student_id, category, title, description, related_test_id, related_article_key, status, created_at)
        VALUES
        (:code, :student_id, :category, :title, :description, :test_id, :article_key, 'OPEN', NOW())
    ");
    $stmt->execute([
        ':code' => $complaintCode,
        ':student_id' => $studentId,
        ':category' => $category,
        ':title' => $title,
        ':description' => $description,
        ':test_id' => $relatedTestId,
        ':article_key' => $relatedArticleKey
    ]);

    $complaintId = (int)$pdo->lastInsertId();

    // Insert initial message into thread
    $msgStmt = $pdo->prepare("
        INSERT INTO support_complaint_messages
        (complaint_id, sender_id, sender_role, message, attachment_url, created_at)
        VALUES
        (:complaint_id, :sender_id, 'STUDENT', :message, :attachment_url, NOW())
    ");
    $msgStmt->execute([
        ':complaint_id' => $complaintId,
        ':sender_id' => $studentId,
        ':message' => $description,
        ':attachment_url' => $attachmentUrl
    ]);

    $pdo->commit();

    // FCM Push Notification to Active Admins
    try {
        require_once __DIR__ . '/../../helpers/fcm_sender.php';
        FcmSender::sendToAdmins(
            "New Support Ticket: {$complaintCode}",
            "Student raised: " . (mb_strlen($title) > 60 ? mb_substr($title, 0, 57) . '...' : $title),
            [
                'type' => 'SUPPORT_NEW',
                'target_screen' => 'ADMIN_COMPLAINTS',
                'complaint_id' => (string)$complaintId,
                'complaint_code' => $complaintCode,
                'category' => 'SUPPORT',
                'channel_id' => 'quizora_support_channel'
            ]
        );
    } catch (Throwable $fcmErr) {
        error_log("FCM notify admin error: " . $fcmErr->getMessage());
    }

    Response::success("Complaint submitted successfully", [
        'id' => $complaintId,
        'complaint_code' => $complaintCode,
        'category' => $category,
        'title' => $title,
        'description' => $description,
        'status' => 'OPEN',
        'attachment_url' => $attachmentUrl,
        'attachment_urls' => $attachmentUrls,
        'created_at' => date('Y-m-d H:i:s')
    ], 201);

} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    Response::error("Failed to submit complaint: " . $e->getMessage(), "DB_ERROR", 500);
}
