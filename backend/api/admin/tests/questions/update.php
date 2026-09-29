<?php
/**
 * Admin Update Question API
 * POST /api/admin/tests/questions/update.php
 *
 * Updates question text, options, correct answers, and marks.
 * Prohibited if test has existing attempts.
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

Validator::requireFields($input, ['test_id', 'question_id', 'question_text', 'options']);

$testId = (int)$input['test_id'];
$questionId = (int)$input['question_id'];
$questionText = trim((string)$input['question_text']);
$marks = (isset($input['marks']) && (float)$input['marks'] > 0) ? (float)$input['marks'] : 1.00;
$topic = isset($input['topic']) ? trim((string)$input['topic']) : null;
$difficulty = isset($input['difficulty']) ? strtoupper(trim((string)$input['difficulty'])) : 'MEDIUM';
$explanation = isset($input['explanation']) ? trim((string)$input['explanation']) : null;
$options = $input['options'];

$pdo = Database::getConnection();

// Check test exists and lifecycle status
$testStmt = $pdo->prepare("SELECT id, status, start_time, end_time FROM tests WHERE id = :id");
$testStmt->execute([':id' => $testId]);
$test = $testStmt->fetch();

if (!$test) {
    Response::error("Test not found.", "TEST_NOT_FOUND", 404);
}

if ($test['status'] === TEST_COMPLETED || $test['status'] === TEST_ARCHIVED) {
    Response::error("Cannot edit questions in a {$test['status']} test.", "TEST_LOCKED", 403);
}

$now = date('Y-m-d H:i:s');
$isLive = ($test['status'] === 'PUBLISHED' && $test['start_time'] <= $now && $test['end_time'] >= $now);
if ($isLive) {
    Response::error("Cannot edit questions while test is LIVE.", "TEST_IS_LIVE", 403);
}

// Check test attempt lock
$attCheck = $pdo->prepare("SELECT COUNT(id) FROM test_attempts WHERE test_id = :id");
$attCheck->execute([':id' => $testId]);
if ((int)$attCheck->fetchColumn() > 0) {
    Response::error("Cannot edit questions: Test has existing student attempts.", "TEST_LOCKED", 403);
}

// Check for duplicate question within this test (excluding current question)
$dupQStmt = $pdo->prepare("
    SELECT q.id
    FROM test_questions tq
    JOIN questions q ON q.id = tq.question_id
    WHERE tq.test_id = :tid AND tq.question_id != :qid AND LOWER(TRIM(q.question_text)) = LOWER(TRIM(:qtext))
    LIMIT 1
");
$dupQStmt->execute([
    ':tid'   => $testId,
    ':qid'   => $questionId,
    ':qtext' => $questionText
]);
if ($dupQStmt->fetch()) {
    Response::error("Another question with identical text already exists in this test.", "DUPLICATE_QUESTION", 422);
}

// Fetch question type
$qCheck = $pdo->prepare("SELECT question_type FROM questions WHERE id = :id");
$qCheck->execute([':id' => $questionId]);
$questionType = $qCheck->fetchColumn();

if (!$questionType) {
    Response::error("Question not found.", "QUESTION_NOT_FOUND", 404);
}

// Option validation rules and duplicate options check
$correctCount = 0;
$seenOptionTexts = [];
foreach ($options as $opt) {
    if (!isset($opt['option_text']) || trim((string)$opt['option_text']) === '') {
        Response::error("Every option must have non-empty option_text.", "INVALID_OPTION_TEXT", 422);
    }
    $normText = mb_strtolower(trim((string)$opt['option_text']));
    if (in_array($normText, $seenOptionTexts, true)) {
        Response::error("Duplicate option detected: options within a question must be unique.", "DUPLICATE_OPTION", 422);
    }
    $seenOptionTexts[] = $normText;

    if (!empty($opt['is_correct'])) {
        $correctCount++;
    }
}

if ($questionType === TYPE_SINGLE_MCQ && (count($options) !== 4 || $correctCount !== 1)) {
    Response::error("SINGLE_MCQ requires 4 options and exactly 1 correct answer.", "INVALID_OPTIONS", 422);
}
if ($questionType === TYPE_MULTI_MCQ && (count($options) !== 4 || $correctCount < 1)) {
    Response::error("MULTI_MCQ requires 4 options and at least 1 correct answer.", "INVALID_OPTIONS", 422);
}
if ($questionType === TYPE_TRUE_FALSE && (count($options) !== 2 || $correctCount !== 1)) {
    Response::error("TRUE_FALSE requires 2 options and exactly 1 correct answer.", "INVALID_OPTIONS", 422);
}

$pdo->beginTransaction();

try {
    // 1. Update questions table
    $qUpdate = $pdo->prepare("
        UPDATE questions
        SET question_text = :text,
            topic = :topic,
            difficulty = :difficulty,
            default_marks = :marks,
            explanation = :explanation
        WHERE id = :id
    ");
    $qUpdate->execute([
        ':text'        => $questionText,
        ':topic'       => $topic,
        ':difficulty'  => in_array($difficulty, ['EASY', 'MEDIUM', 'HARD'], true) ? $difficulty : 'MEDIUM',
        ':marks'       => $marks,
        ':explanation' => $explanation,
        ':id'          => $questionId
    ]);

    // 2. Update weight in test_questions
    $tqUpdate = $pdo->prepare("UPDATE test_questions SET marks = :marks WHERE test_id = :tid AND question_id = :qid");
    $tqUpdate->execute([':marks' => $marks, ':tid' => $testId, ':qid' => $questionId]);

    // 3. Replace options
    $pdo->prepare("DELETE FROM question_options WHERE question_id = :qid")->execute([':qid' => $questionId]);

    $optInsert = $pdo->prepare("
        INSERT INTO question_options (question_id, option_text, option_order, is_correct)
        VALUES (:qid, :text, :order, :is_correct)
    ");
    $orderIndex = 1;
    foreach ($options as $opt) {
        $optInsert->execute([
            ':qid'        => $questionId,
            ':text'       => trim((string)$opt['option_text']),
            ':order'      => $orderIndex,
            ':is_correct' => !empty($opt['is_correct']) ? 1 : 0
        ]);
        $orderIndex++;
    }

    // 4. Update test total_marks
    $pdo->prepare("
        UPDATE tests
        SET total_marks = (SELECT COALESCE(SUM(marks), 0.00) FROM test_questions WHERE test_id = :sum_tid)
        WHERE id = :where_tid
    ")->execute([
        ':sum_tid'   => $testId,
        ':where_tid' => $testId
    ]);

    $pdo->commit();

    ActivityLogger::log($admin['id'], 'QUESTION_UPDATED', 'QUESTION', $questionId, ['test_id' => $testId]);

    Response::success("Question updated successfully.");
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Update question error: " . $e->getMessage());
    Response::error("Failed to update question.", "UPDATE_QUESTION_FAILED", 500);
}
