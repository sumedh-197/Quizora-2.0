<?php
/**
 * Admin Add Question to Test API
 * POST /api/admin/tests/questions/add.php
 *
 * Enforces question option rules:
 * - SINGLE_MCQ: exactly 4 options, exactly 1 correct.
 * - MULTI_MCQ: exactly 4 options, at least 1 correct.
 * - TRUE_FALSE: exactly 2 options, exactly 1 correct.
 * Default marks = 1.00.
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

Validator::requireFields($input, ['test_id', 'question_text', 'options']);

$testId = (int)$input['test_id'];
$questionType = !empty($input['question_type']) 
    ? strtoupper(trim((string)$input['question_type'])) 
    : (isset($input['options']) && count($input['options']) === 2 ? TYPE_TRUE_FALSE : TYPE_SINGLE_MCQ);
$questionText = trim((string)$input['question_text']);
$marks = (isset($input['marks']) && (float)$input['marks'] > 0) ? (float)$input['marks'] : 1.00;
$topic = isset($input['topic']) ? trim((string)$input['topic']) : null;
$difficulty = isset($input['difficulty']) ? strtoupper(trim((string)$input['difficulty'])) : 'MEDIUM';
$explanation = isset($input['explanation']) ? trim((string)$input['explanation']) : null;
$options = $input['options'];

if (!in_array($questionType, [TYPE_SINGLE_MCQ, TYPE_MULTI_MCQ, TYPE_TRUE_FALSE], true)) {
    Response::error("Invalid question type.", "INVALID_QUESTION_TYPE", 422);
}

if (!is_array($options)) {
    Response::error("Options must be an array.", "INVALID_OPTIONS", 422);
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

if ($questionType === TYPE_SINGLE_MCQ) {
    if (count($options) !== 4) {
        Response::error("SINGLE_MCQ must have exactly 4 options.", "INVALID_OPTION_COUNT", 422);
    }
    if ($correctCount !== 1) {
        Response::error("SINGLE_MCQ must have exactly 1 correct option.", "INVALID_CORRECT_COUNT", 422);
    }
} elseif ($questionType === TYPE_MULTI_MCQ) {
    if (count($options) !== 4) {
        Response::error("MULTI_MCQ must have exactly 4 options.", "INVALID_OPTION_COUNT", 422);
    }
    if ($correctCount < 1) {
        Response::error("MULTI_MCQ must have at least 1 correct option.", "INVALID_CORRECT_COUNT", 422);
    }
} elseif ($questionType === TYPE_TRUE_FALSE) {
    if (count($options) !== 2) {
        Response::error("TRUE_FALSE must have exactly 2 options.", "INVALID_OPTION_COUNT", 422);
    }
    if ($correctCount !== 1) {
        Response::error("TRUE_FALSE must have exactly 1 correct option.", "INVALID_CORRECT_COUNT", 422);
    }
}

$pdo = Database::getConnection();

// Check test exists and lock status
$testStmt = $pdo->prepare("SELECT id, subject, status, start_time, end_time FROM tests WHERE id = :id");
$testStmt->execute([':id' => $testId]);
$test = $testStmt->fetch();
if (!$test) {
    Response::error("Test not found.", "TEST_NOT_FOUND", 404);
}

if ($test['status'] === TEST_COMPLETED || $test['status'] === TEST_ARCHIVED) {
    Response::error("Cannot add questions to a {$test['status']} test.", "TEST_LOCKED", 403);
}

$now = date('Y-m-d H:i:s');
$isLive = ($test['status'] === 'PUBLISHED' && $test['start_time'] <= $now && $test['end_time'] >= $now);
if ($isLive) {
    Response::error("Cannot add questions while test is LIVE.", "TEST_IS_LIVE", 403);
}

// Prohibit modification if test already attempted
$attCheck = $pdo->prepare("SELECT COUNT(id) FROM test_attempts WHERE test_id = :id");
$attCheck->execute([':id' => $testId]);
if ((int)$attCheck->fetchColumn() > 0) {
    Response::error("Cannot add questions: Test already has student attempts.", "TEST_LOCKED", 403);
}

// Check for duplicate question within this test
$dupQStmt = $pdo->prepare("
    SELECT q.id
    FROM test_questions tq
    JOIN questions q ON q.id = tq.question_id
    WHERE tq.test_id = :tid AND LOWER(TRIM(q.question_text)) = LOWER(TRIM(:qtext))
    LIMIT 1
");
$dupQStmt->execute([
    ':tid'   => $testId,
    ':qtext' => $questionText
]);
if ($dupQStmt->fetch()) {
    Response::error("A question with identical text already exists in this test.", "DUPLICATE_QUESTION", 422);
}

// -------------------------------------------------------------
// Transactional Insertion of Question, Options, and Test Link
// -------------------------------------------------------------
$pdo->beginTransaction();

try {
    // 1. Insert question
    $qInsert = $pdo->prepare("
        INSERT INTO questions (
            question_type, question_text, subject, topic, difficulty,
            default_marks, explanation, created_by_admin_id
        ) VALUES (
            :type, :text, :subject, :topic, :difficulty,
            :marks, :explanation, :created_by
        )
    ");
    $qInsert->execute([
        ':type'        => $questionType,
        ':text'        => $questionText,
        ':subject'     => $test['subject'],
        ':topic'       => $topic,
        ':difficulty'  => in_array($difficulty, ['EASY', 'MEDIUM', 'HARD'], true) ? $difficulty : 'MEDIUM',
        ':marks'       => $marks,
        ':explanation' => $explanation,
        ':created_by'  => $admin['id']
    ]);
    $questionId = (int)$pdo->lastInsertId();

    // 2. Insert question options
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

    // 3. Determine next question_order in this test
    $orderStmt = $pdo->prepare("SELECT COALESCE(MAX(question_order), 0) + 1 FROM test_questions WHERE test_id = :tid");
    $orderStmt->execute([':tid' => $testId]);
    $nextOrder = (int)$orderStmt->fetchColumn();

    // 4. Link question to test
    $tqInsert = $pdo->prepare("
        INSERT INTO test_questions (test_id, question_id, question_order, marks)
        VALUES (:tid, :qid, :qorder, :marks)
    ");
    $tqInsert->execute([
        ':tid'    => $testId,
        ':qid'    => $questionId,
        ':qorder' => $nextOrder,
        ':marks'  => $marks
    ]);

    // 5. Update test total_marks
    $pdo->prepare("
        UPDATE tests
        SET total_marks = (SELECT COALESCE(SUM(marks), 0.00) FROM test_questions WHERE test_id = :sum_tid)
        WHERE id = :where_tid
    ")->execute([
        ':sum_tid'   => $testId,
        ':where_tid' => $testId
    ]);

    $pdo->commit();

    ActivityLogger::log($admin['id'], 'QUESTION_ADDED', 'QUESTION', $questionId, [
        'test_id'       => $testId,
        'question_type' => $questionType
    ]);

    Response::success("Question added successfully to test", [
        'question_id'    => $questionId,
        'test_id'        => $testId,
        'question_order' => $nextOrder
    ], 201);
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Add question error: " . $e->getMessage());
    Response::error("Failed to add question to test.", "ADD_QUESTION_FAILED", 500);
}
