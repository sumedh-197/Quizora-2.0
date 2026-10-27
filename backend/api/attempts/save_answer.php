<?php
/**
 * Save Attempt Answer API
 * POST /api/attempts/save_answer.php
 *
 * Persists student draft answer per question during the test.
 * Never accepts score, is_correct, or percentage from client.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$student = RoleMiddleware::requireStudent();
$studentId = $student['id'];
$input = Response::getJsonInput();

Validator::requireFields($input, ['attempt_id', 'question_id']);

$attemptId = (int)$input['attempt_id'];
$questionId = (int)$input['question_id'];
$selectedOptionIds = isset($input['selected_option_ids']) && is_array($input['selected_option_ids'])
    ? array_map('intval', $input['selected_option_ids'])
    : [];
if (empty($selectedOptionIds) && isset($input['selected_option_id']) && $input['selected_option_id'] !== null && $input['selected_option_id'] !== '') {
    $selectedOptionIds = [(int)$input['selected_option_id']];
}
$isMarkedForReview = !empty($input['is_marked_for_review']) ? 1 : 0;

$pdo = Database::getConnection();

// 1. Verify attempt ownership, status, and deadline
$attStmt = $pdo->prepare("
    SELECT id, test_id, student_id, status, server_deadline
    FROM test_attempts
    WHERE id = :id AND student_id = :sid
");
$attStmt->execute([':id' => $attemptId, ':sid' => $studentId]);
$attempt = $attStmt->fetch();

if (!$attempt) {
    Response::error("Test attempt not found or does not belong to you.", "ATTEMPT_NOT_FOUND", 404);
}

if ($attempt['status'] !== ATTEMPT_IN_PROGRESS) {
    Response::error("Attempt is already finalized ({$attempt['status']}). Answers cannot be modified.", "ATTEMPT_CLOSED", 400);
}

if (strtotime($attempt['server_deadline']) < time()) {
    // Automatically flag as timed out
    $pdo->prepare("UPDATE test_attempts SET status = 'TIMED_OUT', submission_time = NOW() WHERE id = :id")
        ->execute([':id' => $attemptId]);
    Response::error("Test deadline has expired. No further answer submissions accepted.", "TEST_TIMED_OUT", 400);
}

// 2. Verify question belongs to this test and check option count constraints
$qStmt = $pdo->prepare("
    SELECT q.id, q.question_type
    FROM test_questions tq
    JOIN questions q ON q.id = tq.question_id
    WHERE tq.test_id = :tid AND tq.question_id = :qid
");
$qStmt->execute([':tid' => $attempt['test_id'], ':qid' => $questionId]);
$question = $qStmt->fetch();

if (!$question) {
    Response::error("Question does not belong to this active test.", "INVALID_QUESTION", 422);
}

$qType = $question['question_type'];

// Validate option count per question type
if (!empty($selectedOptionIds)) {
    if ($qType === TYPE_SINGLE_MCQ || $qType === TYPE_TRUE_FALSE) {
        if (count($selectedOptionIds) > 1) {
            Response::error("Multiple options not permitted for {$qType}.", "INVALID_OPTION_COUNT", 422);
        }
    }

    // Verify option IDs belong to this question
    $inPlaceholders = implode(',', array_fill(0, count($selectedOptionIds), '?'));
    $checkOpts = $pdo->prepare("
        SELECT COUNT(id) FROM question_options
        WHERE question_id = ? AND id IN ($inPlaceholders)
    ");
    $checkOpts->execute(array_merge([$questionId], $selectedOptionIds));
    $validCount = (int)$checkOpts->fetchColumn();

    if ($validCount !== count($selectedOptionIds)) {
        Response::error("One or more selected options do not belong to this question.", "INVALID_OPTIONS", 422);
    }
}

$isAnswered = !empty($selectedOptionIds) ? 1 : 0;
$jsonSelected = !empty($selectedOptionIds) ? json_encode(array_values($selectedOptionIds)) : null;

// 3. Upsert answer row
$upsert = $pdo->prepare("
    INSERT INTO attempt_answers (
        attempt_id, question_id, selected_option_ids, is_answered, is_marked_for_review
    ) VALUES (
        :attempt_id, :question_id, :selected_option_ids, :is_answered, :is_marked_for_review
    )
    ON DUPLICATE KEY UPDATE
        selected_option_ids = VALUES(selected_option_ids),
        is_answered = VALUES(is_answered),
        is_marked_for_review = VALUES(is_marked_for_review),
        updated_at = CURRENT_TIMESTAMP
");

$upsert->execute([
    ':attempt_id'            => $attemptId,
    ':question_id'           => $questionId,
    ':selected_option_ids'   => $jsonSelected,
    ':is_answered'           => $isAnswered,
    ':is_marked_for_review'  => $isMarkedForReview
]);

Response::success("Answer draft saved", [
    'question_id'          => $questionId,
    'is_answered'          => (bool)$isAnswered,
    'is_marked_for_review' => (bool)$isMarkedForReview
]);
