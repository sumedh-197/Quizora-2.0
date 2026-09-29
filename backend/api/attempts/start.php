<?php
/**
 * Start Test Attempt API
 * POST /api/attempts/start.php
 *
 * CRITICAL SECURITY:
 * Server authoritative start time and deadline calculation.
 * Question options NEVER expose is_correct or internal answer indices.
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

if (($student['status'] ?? '') !== USER_ACTIVE) {
    Response::error("Your student account is not active. Please contact the administrator.", "ACCOUNT_INACTIVE", 403);
}

if (($student['approval_status'] ?? '') !== STATUS_APPROVED) {
    Response::error("Your student registration is pending administrator approval.", "ACCOUNT_PENDING", 403);
}

$input = Response::getJsonInput();

Validator::requireFields($input, ['test_id']);
$testId = (int)$input['test_id'];

$pdo = Database::getConnection();

// 1. Verify test exists, is published, and load scheduling parameters
$testStmt = $pdo->prepare("
    SELECT id, title, subject, schedule_mode, start_time, end_time,
           duration_minutes, total_marks, negative_mark_per_question, status
    FROM tests
    WHERE id = :id AND status = 'PUBLISHED'
");
$testStmt->execute([':id' => $testId]);
$test = $testStmt->fetch();

if (!$test) {
    Response::error("Test not found or is not currently active.", "TEST_NOT_FOUND", 404);
}

// 2. Verify assignment in test_assignments
$assignStmt = $pdo->prepare("SELECT id FROM test_assignments WHERE test_id = :tid AND student_id = :sid");
$assignStmt->execute([':tid' => $testId, ':sid' => $studentId]);
if (!$assignStmt->fetch()) {
    Response::error("Access denied. You are not assigned to take this assessment.", "UNAUTHORIZED_ATTEMPT", 403);
}

// 3. Verify no prior attempt exists (One attempt per student per test)
$existingStmt = $pdo->prepare("SELECT id, status, server_deadline FROM test_attempts WHERE test_id = :tid AND student_id = :sid");
$existingStmt->execute([':tid' => $testId, ':sid' => $studentId]);
$existing = $existingStmt->fetch();

if ($existing) {
    if ($existing['status'] === ATTEMPT_IN_PROGRESS) {
        // Return resume info if still within deadline
        if (strtotime($existing['server_deadline']) > time()) {
            // Proceed to return questions for ongoing attempt
            $attemptId = (int)$existing['id'];
            $deadline = $existing['server_deadline'];
            // Skip insertion, jump to questions return below
            goto returnQuestions;
        } else {
            // Auto timeout expired attempt
            $pdo->prepare("UPDATE test_attempts SET status = 'TIMED_OUT', submission_time = NOW() WHERE id = :id")
                ->execute([':id' => $existing['id']]);
            Response::error("Your test attempt duration has expired.", "ATTEMPT_EXPIRED", 400);
        }
    } else {
        Response::error("You have already completed or submitted this test. Repeat attempts are prohibited.", "ATTEMPT_ALREADY_EXISTS", 409);
    }
}

// 4. Validate schedule window
$now = time();
$startTime = strtotime($test['start_time']);
$endTime = strtotime($test['end_time']);
$durationSec = (int)$test['duration_minutes'] * 60;

if ($test['schedule_mode'] === SCHEDULE_FIXED) {
    if ($now < $startTime) {
        Response::error("This scheduled test has not started yet. Starts at: " . $test['start_time'], "TEST_NOT_STARTED", 400);
    }
    if ($now > $endTime) {
        Response::error("This scheduled test has already concluded.", "TEST_CONCLUDED", 400);
    }
    // Fixed deadline
    $serverStart = date('Y-m-d H:i:s', $now);
    $serverDeadline = $test['end_time'];
} else {
    // FLEXIBLE mode
    if ($now < $startTime) {
        Response::error("Test window is not open yet. Available from: " . $test['start_time'], "TEST_WINDOW_NOT_OPEN", 400);
    }
    if ($now > $endTime) {
        Response::error("Test availability window has closed.", "TEST_WINDOW_CLOSED", 400);
    }

    $serverStart = date('Y-m-d H:i:s', $now);
    // Student deadline is min(now + duration, test end_time)
    $calculatedDeadlineSec = min($now + $durationSec, $endTime);
    $serverDeadline = date('Y-m-d H:i:s', $calculatedDeadlineSec);
}

// 5. Ensure test has questions
$qCountStmt = $pdo->prepare("SELECT COUNT(id) FROM test_questions WHERE test_id = :tid");
$qCountStmt->execute([':tid' => $testId]);
$totalQ = (int)$qCountStmt->fetchColumn();
if ($totalQ === 0) {
    Response::error("This test does not contain any questions yet.", "TEST_EMPTY", 400);
}

// 6. Begin transaction and create test_attempt
$pdo->beginTransaction();

try {
    $insertAttempt = $pdo->prepare("
        INSERT INTO test_attempts (
            test_id, student_id, status, server_start_time, server_deadline,
            total_questions, total_marks
        ) VALUES (
            :test_id, :student_id, 'IN_PROGRESS', :start_time, :deadline,
            :total_q, :total_marks
        )
    ");
    $insertAttempt->execute([
        ':test_id'     => $testId,
        ':student_id'  => $studentId,
        ':start_time'  => $serverStart,
        ':deadline'    => $serverDeadline,
        ':total_q'     => $totalQ,
        ':total_marks' => (float)$test['total_marks']
    ]);

    $attemptId = (int)$pdo->lastInsertId();
    $deadline = $serverDeadline;

    $pdo->commit();

    ActivityLogger::log($studentId, 'TEST_STARTED', 'ATTEMPT', $attemptId, [
        'test_id'  => $testId,
        'deadline' => $deadline
    ]);
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Test start transaction error: " . $e->getMessage());
    Response::error("Could not initiate test attempt.", "ATTEMPT_START_FAILED", 500);
}

// 7. Fetch questions and safe options (NEVER LEAK is_correct!)
returnQuestions:

$qStmt = $pdo->prepare("
    SELECT q.id as question_id, q.question_type, q.question_text, q.subject,
           tq.marks, tq.question_order
    FROM test_questions tq
    JOIN questions q ON q.id = tq.question_id
    WHERE tq.test_id = :test_id
    ORDER BY tq.question_order ASC
");
$qStmt->execute([':test_id' => $testId]);
$questionRows = $qStmt->fetchAll();

$optionsStmt = $pdo->prepare("
    SELECT qo.id as option_id, qo.question_id, qo.option_text, qo.option_order
    FROM question_options qo
    JOIN test_questions tq ON tq.question_id = qo.question_id
    WHERE tq.test_id = :test_id
    ORDER BY qo.question_id ASC, qo.option_order ASC
");
$optionsStmt->execute([':test_id' => $testId]);
$optionsByQ = [];
while ($opt = $optionsStmt->fetch()) {
    $qid = (int)$opt['question_id'];
    $optionsByQ[$qid][] = [
        'option_id'    => (int)$opt['option_id'],
        'option_text'  => $opt['option_text'],
        'option_order' => (int)$opt['option_order']
    ];
}

// Load any existing student draft answers if resuming
$ansStmt = $pdo->prepare("
    SELECT question_id, selected_option_ids, is_marked_for_review
    FROM attempt_answers
    WHERE attempt_id = :attempt_id
");
$ansStmt->execute([':attempt_id' => $attemptId]);
$savedAnswers = [];
while ($ans = $ansStmt->fetch()) {
    $qid = (int)$ans['question_id'];
    $savedAnswers[$qid] = [
        'selected_option_ids'  => !empty($ans['selected_option_ids']) ? json_decode($ans['selected_option_ids'], true) : [],
        'is_marked_for_review' => (bool)$ans['is_marked_for_review']
    ];
}

$questionsPayload = [];
foreach ($questionRows as $qr) {
    $qid = (int)$qr['question_id'];
    $saved = $savedAnswers[$qid] ?? null;

    $questionsPayload[] = [
        'question_id'          => $qid,
        'question_order'       => (int)$qr['question_order'],
        'question_type'        => $qr['question_type'],
        'question_text'        => $qr['question_text'],
        'marks'                => (float)$qr['marks'],
        'options'              => $optionsByQ[$qid] ?? [],
        'selected_option_ids'  => $saved['selected_option_ids'] ?? [],
        'is_marked_for_review' => $saved['is_marked_for_review'] ?? false
    ];
}

Response::success("Test attempt initiated successfully", [
    'attempt_id'                 => $attemptId,
    'test_id'                    => $testId,
    'title'                      => $test['title'],
    'server_deadline'            => $deadline,
    'remaining_seconds'          => max(0, strtotime($deadline) - time()),
    'duration_minutes'           => (int)$test['duration_minutes'],
    'negative_mark_per_question' => (float)$test['negative_mark_per_question'],
    'questions'                  => $questionsPayload
]);
