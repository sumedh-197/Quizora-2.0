<?php
/**
 * Admin Test Questions API
 * GET /api/admin/tests/questions.php?test_id={id}
 *
 * Exposes questions with option details and correct answers for administrative inspection.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

RoleMiddleware::requireAdmin();
$testId = isset($_GET['test_id']) ? (int)$_GET['test_id'] : 0;

if ($testId <= 0) {
    Response::error("Valid test_id parameter is required.", "INVALID_TEST_ID", 400);
}

$pdo = Database::getConnection();

// Fetch test questions
$qStmt = $pdo->prepare("
    SELECT q.id as question_id, q.question_type, q.question_text, q.subject,
           q.topic, q.difficulty, q.explanation,
           tq.id as test_question_id, tq.question_order, tq.marks
    FROM test_questions tq
    JOIN questions q ON q.id = tq.question_id
    WHERE tq.test_id = :test_id
    ORDER BY tq.question_order ASC
");
$qStmt->execute([':test_id' => $testId]);
$questions = $qStmt->fetchAll();

// Fetch options for each question
$optStmt = $pdo->prepare("
    SELECT qo.id as option_id, qo.question_id, qo.option_text, qo.option_order, qo.is_correct
    FROM question_options qo
    JOIN test_questions tq ON tq.question_id = qo.question_id
    WHERE tq.test_id = :test_id
    ORDER BY qo.question_id ASC, qo.option_order ASC
");
$optStmt->execute([':test_id' => $testId]);
$optionsByQ = [];
while ($row = $optStmt->fetch()) {
    $qid = (int)$row['question_id'];
    $optionsByQ[$qid][] = [
        'option_id'    => (int)$row['option_id'],
        'option_text'  => $row['option_text'],
        'option_order' => (int)$row['option_order'],
        'is_correct'   => (bool)$row['is_correct']
    ];
}

$formatted = [];
foreach ($questions as $q) {
    $qid = (int)$q['question_id'];
    $formatted[] = [
        'test_question_id' => (int)$q['test_question_id'],
        'question_id'      => $qid,
        'question_order'   => (int)$q['question_order'],
        'marks'            => (float)$q['marks'],
        'question_type'    => $q['question_type'],
        'question_text'    => $q['question_text'],
        'subject'          => $q['subject'],
        'topic'            => $q['topic'],
        'difficulty'       => $q['difficulty'],
        'explanation'      => $q['explanation'],
        'options'          => $optionsByQ[$qid] ?? []
    ];
}

Response::success("Questions retrieved", ['questions' => $formatted]);
