<?php
/**
 * Student Test Details API
 * GET /api/student/test_details.php?id={test_id}
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$student = RoleMiddleware::requireStudent();
$studentId = $student['id'];
$testId = isset($_GET['id']) ? (int)$_GET['id'] : 0;

if ($testId <= 0) {
    Response::error("Valid test ID is required.", "INVALID_TEST_ID", 400);
}

$pdo = Database::getConnection();

// Verify assignment
$assignStmt = $pdo->prepare("SELECT id FROM test_assignments WHERE test_id = :tid AND student_id = :sid");
$assignStmt->execute([':tid' => $testId, ':sid' => $studentId]);
if (!$assignStmt->fetch()) {
    Response::error("Access denied. You are not assigned to this test.", "UNASSIGNED_TEST", 403);
}

// Fetch test
$testStmt = $pdo->prepare("
    SELECT id, title, description, subject, schedule_mode, start_time, end_time,
           duration_minutes, total_marks, negative_mark_per_question, is_result_published,
           result_mode, status
    FROM tests
    WHERE id = :id AND status = 'PUBLISHED'
");
$testStmt->execute([':id' => $testId]);
$test = $testStmt->fetch();

if (!$test) {
    Response::error("Test not found or not published.", "TEST_NOT_FOUND", 404);
}

// Check existing attempt
$attemptStmt = $pdo->prepare("
    SELECT id, status, server_start_time, server_deadline, submission_time, score, percentage
    FROM test_attempts
    WHERE test_id = :tid AND student_id = :sid
");
$attemptStmt->execute([':tid' => $testId, ':sid' => $studentId]);
$attempt = $attemptStmt->fetch();

// Count total questions
$qCountStmt = $pdo->prepare("SELECT COUNT(id) FROM test_questions WHERE test_id = :tid");
$qCountStmt->execute([':tid' => $testId]);
$questionCount = (int)$qCountStmt->fetchColumn();

$isPub = ((int)$test['is_result_published'] === 1) || (($test['result_mode'] ?? 'MANUAL') === 'INSTANT');

$now = date('Y-m-d H:i:s');
$nowSec = time();
$hasAttempt = !empty($attempt);
$attemptStatus = $attempt['status'] ?? null;
$attemptId = $attempt ? (int)$attempt['id'] : null;

$startSec = !empty($test['start_time']) ? strtotime($test['start_time']) : 0;
$endSec = !empty($test['end_time']) ? strtotime($test['end_time']) : 0;

$isUpcoming = ($startSec > 0 && $startSec > $nowSec);
$isExpired = ($endSec > 0 && $endSec < $nowSec);

$canResume = false;
if ($attempt && $attempt['status'] === 'IN_PROGRESS') {
    if (!empty($attempt['server_deadline']) && strtotime($attempt['server_deadline']) > $nowSec) {
        $canResume = true;
    }
}

$canStart = (!$isUpcoming && !$isExpired && (!$hasAttempt || $canResume));

Response::success("Test details retrieved", [
    'test' => [
        'id'                         => (int)$test['id'],
        'title'                      => $test['title'],
        'description'                => $test['description'],
        'subject'                    => $test['subject'],
        'schedule_mode'              => $test['schedule_mode'],
        'start_time'                 => $test['start_time'],
        'end_time'                   => $test['end_time'],
        'duration_minutes'           => (int)$test['duration_minutes'],
        'total_marks'                => (float)$test['total_marks'],
        'negative_mark_per_question' => (float)$test['negative_mark_per_question'],
        'question_count'             => $questionCount,
        'is_result_published'        => $isPub,
        'result_mode'                => $test['result_mode'] ?? 'MANUAL',
        'has_attempt'                => $hasAttempt,
        'attempt_status'             => $attemptStatus,
        'attempt_id'                 => $attemptId,
        'can_start'                  => $canStart,
        'can_resume'                 => $canResume,
        'is_upcoming'                => $isUpcoming,
        'is_expired'                 => $isExpired,
        'server_time'                => $now
    ],
    'server_time' => $now,
    'attempt' => $attempt ? [
        'id'             => (int)$attempt['id'],
        'status'         => $attempt['status'],
        'deadline'       => $attempt['server_deadline'],
        'score'          => ($isPub && $attempt['score'] !== null) ? (float)$attempt['score'] : null,
        'percentage'     => ($isPub && $attempt['percentage'] !== null) ? (float)$attempt['percentage'] : null
    ] : null
]);
