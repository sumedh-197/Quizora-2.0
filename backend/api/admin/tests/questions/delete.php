<?php
/**
 * Admin Delete Question from Test API
 * POST /api/admin/tests/questions/delete.php
 *
 * Removes question link and updates test total marks.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../../helpers/response.php';
require_once __DIR__ . '/../../../../helpers/validator.php';
require_once __DIR__ . '/../../../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$input = Response::getJsonInput();

Validator::requireFields($input, ['test_id', 'question_id']);
$testId = (int)$input['test_id'];
$questionId = (int)$input['question_id'];

$pdo = Database::getConnection();

// Check test exists and lifecycle status
$testStmt = $pdo->prepare("SELECT id, status, start_time, end_time FROM tests WHERE id = :id");
$testStmt->execute([':id' => $testId]);
$test = $testStmt->fetch();

if (!$test) {
    Response::error("Test not found.", "TEST_NOT_FOUND", 404);
}

if ($test['status'] === TEST_COMPLETED || $test['status'] === TEST_ARCHIVED) {
    Response::error("Cannot delete questions from a {$test['status']} test.", "TEST_LOCKED", 403);
}

$now = date('Y-m-d H:i:s');
$isLive = ($test['status'] === 'PUBLISHED' && $test['start_time'] <= $now && $test['end_time'] >= $now);
if ($isLive) {
    Response::error("Cannot remove questions while test is LIVE.", "TEST_IS_LIVE", 403);
}

// Check test attempt lock
$attCheck = $pdo->prepare("SELECT COUNT(id) FROM test_attempts WHERE test_id = :id");
$attCheck->execute([':id' => $testId]);
if ((int)$attCheck->fetchColumn() > 0) {
    Response::error("Cannot remove question: Test has existing student attempts.", "TEST_LOCKED", 403);
}

$pdo->beginTransaction();

try {
    $delTq = $pdo->prepare("DELETE FROM test_questions WHERE test_id = :tid AND question_id = :qid");
    $delTq->execute([':tid' => $testId, ':qid' => $questionId]);

    // Clean up orphan question if not referenced in any other test
    $orphanCheck = $pdo->prepare("SELECT COUNT(id) FROM test_questions WHERE question_id = :qid");
    $orphanCheck->execute([':qid' => $questionId]);
    if ((int)$orphanCheck->fetchColumn() === 0) {
        $pdo->prepare("DELETE FROM questions WHERE id = :qid")->execute([':qid' => $questionId]);
    }

    // Update test total_marks
    $pdo->prepare("
        UPDATE tests
        SET total_marks = (SELECT COALESCE(SUM(marks), 0.00) FROM test_questions WHERE test_id = :sum_tid)
        WHERE id = :where_tid
    ")->execute([
        ':sum_tid'   => $testId,
        ':where_tid' => $testId
    ]);

    $pdo->commit();

    ActivityLogger::log($admin['id'], 'QUESTION_DELETED', 'QUESTION', $questionId, ['test_id' => $testId]);

    Response::success("Question removed from test successfully.");
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Delete question error: " . $e->getMessage());
    Response::error("Failed to delete question from test.", "DELETE_QUESTION_FAILED", 500);
}
