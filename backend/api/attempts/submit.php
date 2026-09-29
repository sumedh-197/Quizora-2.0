<?php
/**
 * Submit Test Attempt API
 * POST /api/attempts/submit.php
 *
 * Concludes test attempt, locks attempt row, performs authoritative grading,
 * and records stats. Prevent duplicate submissions.
 * NO PASSING MARKS OR PASS/FAIL CALCULATION.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/scoring.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$student = RoleMiddleware::requireStudent();
$studentId = $student['id'];
$input = Response::getJsonInput();

Validator::requireFields($input, ['attempt_id']);
$attemptId = (int)$input['attempt_id'];

$pdo = Database::getConnection();

// 1. Begin transaction and row-lock attempt
$pdo->beginTransaction();

try {
    $attStmt = $pdo->prepare("
        SELECT id, test_id, student_id, status, server_start_time, server_deadline
        FROM test_attempts
        WHERE id = :id AND student_id = :sid
        FOR UPDATE
    ");
    $attStmt->execute([':id' => $attemptId, ':sid' => $studentId]);
    $attempt = $attStmt->fetch();

    if (!$attempt) {
        $pdo->rollBack();
        Response::error("Attempt not found or unauthorized.", "ATTEMPT_NOT_FOUND", 404);
    }

    if ($attempt['status'] !== ATTEMPT_IN_PROGRESS) {
        // Attempt has already been submitted or timed out: handle duplicate submit idempotently
        $fullAttStmt = $pdo->prepare("SELECT * FROM test_attempts WHERE id = :id");
        $fullAttStmt->execute([':id' => $attemptId]);
        $fullAttempt = $fullAttStmt->fetch();

        $testStmt = $pdo->prepare("SELECT result_mode, is_result_published FROM tests WHERE id = :id");
        $testStmt->execute([':id' => $attempt['test_id']]);
        $testMeta = $testStmt->fetch();

        $resultMode = $testMeta['result_mode'] ?? 'MANUAL';
        $isPublished = ((int)($testMeta['is_result_published'] ?? 0) === 1) || ($resultMode === 'INSTANT');

        $pdo->commit();

        if (!$isPublished) {
            Response::success("Test attempt already submitted. Results will be available once released by the administrator.", [
                'attempt_id'          => $attemptId,
                'status'              => $fullAttempt['status'],
                'is_result_published' => false
            ]);
        } else {
            Response::success("Test attempt already submitted.", [
                'attempt_id'          => $attemptId,
                'status'              => $fullAttempt['status'],
                'is_result_published' => true,
                'total_questions'     => (int)$fullAttempt['total_questions'],
                'answered_count'      => (int)$fullAttempt['answered_count'],
                'correct_count'       => (int)$fullAttempt['correct_count'],
                'wrong_count'         => (int)$fullAttempt['wrong_count'],
                'unanswered_count'    => (int)$fullAttempt['unanswered_count'],
                'total_marks'         => (float)$fullAttempt['total_marks'],
                'score'               => (float)$fullAttempt['score'],
                'percentage'          => (float)$fullAttempt['percentage']
            ]);
        }
    }

    $now = time();
    $deadlineSec = strtotime($attempt['server_deadline']);
    $status = ($now > $deadlineSec) ? ATTEMPT_TIMED_OUT : ATTEMPT_SUBMITTED;
    $timeTakenSec = max(0, $now - strtotime($attempt['server_start_time']));

    // 2. Perform server-side grading
    $evaluation = ScoringEngine::evaluateAttempt($pdo, $attemptId, (int)$attempt['test_id']);

    // 3. Update test_attempts row with definitive results
    $updateStmt = $pdo->prepare("
        UPDATE test_attempts
        SET status = :status,
            submission_time = NOW(),
            time_taken_seconds = :time_taken,
            total_questions = :total_q,
            answered_count = :answered_count,
            correct_count = :correct_count,
            wrong_count = :wrong_count,
            unanswered_count = :unanswered_count,
            total_marks = :total_marks,
            score = :score,
            percentage = :percentage
        WHERE id = :id
    ");

    $updateStmt->execute([
        ':status'           => $status,
        ':time_taken'       => $timeTakenSec,
        ':total_q'          => $evaluation['total_questions'],
        ':answered_count'   => $evaluation['answered_count'],
        ':correct_count'    => $evaluation['correct_count'],
        ':wrong_count'      => $evaluation['wrong_count'],
        ':unanswered_count' => $evaluation['unanswered_count'],
        ':total_marks'      => $evaluation['total_marks'],
        ':score'            => $evaluation['score'],
        ':percentage'       => $evaluation['percentage'],
        ':id'               => $attemptId
    ]);

    // 4. Fetch test result mode and publish flag
    $testStmt = $pdo->prepare("SELECT result_mode, is_result_published FROM tests WHERE id = :id");
    $testStmt->execute([':id' => $attempt['test_id']]);
    $testMeta = $testStmt->fetch();

    $resultMode = $testMeta['result_mode'] ?? 'MANUAL';
    $isPublished = (int)($testMeta['is_result_published'] ?? 0) === 1;

    // If result_mode is INSTANT, results are immediately visible to the student upon submission
    if ($resultMode === 'INSTANT') {
        $isPublished = true;
    }

    $pdo->commit();

    ActivityLogger::log($studentId, 'TEST_SUBMITTED', 'ATTEMPT', $attemptId, [
        'status' => $status,
        'score'  => $evaluation['score']
    ]);

    // Format response based on result publication state
    if (!$isPublished) {
        Response::success("Test submitted successfully. Results will be available once released by the administrator.", [
            'attempt_id'          => $attemptId,
            'status'              => $status,
            'is_result_published' => false
        ]);
    } else {
        Response::success("Test submitted and evaluated successfully.", [
            'attempt_id'          => $attemptId,
            'status'              => $status,
            'is_result_published' => true,
            'total_questions'     => $evaluation['total_questions'],
            'answered_count'      => $evaluation['answered_count'],
            'correct_count'       => $evaluation['correct_count'],
            'wrong_count'         => $evaluation['wrong_count'],
            'unanswered_count'    => $evaluation['unanswered_count'],
            'total_marks'         => $evaluation['total_marks'],
            'score'               => $evaluation['score'],
            'percentage'          => $evaluation['percentage']
        ]);
    }
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Test submission error: " . $e->getMessage());
    Response::error("Failed to process test submission.", "SUBMISSION_FAILED", 500);
}
