<?php
/**
 * Student Feedback API
 * POST /api/student/feedback.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$student = RoleMiddleware::requireStudent();
$studentId = $student['id'];
$input = Response::getJsonInput();

Validator::requireFields($input, ['rating', 'message']);

$rating = (int)$input['rating'];
if ($rating < 1 || $rating > 5) {
    Response::error("Rating must be between 1 and 5.", "INVALID_RATING", 422);
}

$category = isset($input['category']) ? strtoupper(trim((string)$input['category'])) : 'GENERAL';
$validCategories = ['TEST_EXPERIENCE', 'APP_PERFORMANCE', 'QUESTION_ERROR', 'GENERAL'];
if (!in_array($category, $validCategories, true)) {
    $category = 'GENERAL';
}

$message = trim((string)$input['message']);
if (strlen($message) < 5) {
    Response::error("Feedback message must be at least 5 characters.", "SHORT_MESSAGE", 422);
}

$pdo = Database::getConnection();
$stmt = $pdo->prepare("
    INSERT INTO feedbacks (student_id, category, rating, message, status)
    VALUES (:student_id, :category, :rating, :message, 'NEW')
");
$stmt->execute([
    ':student_id' => $studentId,
    ':category'   => $category,
    ':rating'     => $rating,
    ':message'    => $message
]);

$feedbackId = (int)$pdo->lastInsertId();

ActivityLogger::log($studentId, 'FEEDBACK_SUBMITTED', 'FEEDBACK', $feedbackId, [
    'rating'   => $rating,
    'category' => $category
]);

Response::success("Thank you! Your feedback has been submitted successfully.", ['feedback_id' => $feedbackId], 201);
