<?php
/**
 * View Attempt Results API
 * GET /api/results/view.php?attempt_id={id}
 *
 * Enforces test.is_result_published protection.
 * If unpublished, returns strict message with score and questions hidden.
 * If published, returns full review, options, and server evaluated marks.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$user = AuthMiddleware::authenticate();
$attemptId = isset($_GET['attempt_id']) ? (int)$_GET['attempt_id'] : 0;
$testId = isset($_GET['test_id']) ? (int)$_GET['test_id'] : 0;

$pdo = Database::getConnection();

if ($attemptId <= 0 && $testId > 0 && $user['role'] === ROLE_STUDENT) {
    $lookupStmt = $pdo->prepare("SELECT id FROM test_attempts WHERE test_id = :tid AND student_id = :sid ORDER BY id DESC LIMIT 1");
    $lookupStmt->execute([':tid' => $testId, ':sid' => $user['id']]);
    $attemptId = (int)$lookupStmt->fetchColumn();
}

if ($attemptId <= 0) {
    Response::error("Valid attempt ID is required.", "INVALID_ATTEMPT_ID", 400);
}

// Fetch attempt and linked test
$attStmt = $pdo->prepare("
    SELECT a.id as attempt_id, a.test_id, a.student_id, a.status, a.server_start_time,
           a.submission_time, a.time_taken_seconds, a.total_questions, a.answered_count,
           a.correct_count, a.wrong_count, a.unanswered_count, a.total_marks, a.score,
           a.percentage, t.title, t.subject, t.duration_minutes, t.is_result_published,
           t.result_mode, t.schedule_mode, t.start_time, t.end_time, t.status as test_status,
           t.negative_mark_per_question,
           u.first_name, u.last_name, u.email, u.mobile_number, c.class_name,
           admin.first_name as creator_first, admin.last_name as creator_last
    FROM test_attempts a
    JOIN tests t ON t.id = a.test_id
    JOIN users u ON u.id = a.student_id
    LEFT JOIN classes c ON c.id = u.class_id
    LEFT JOIN users admin ON admin.id = t.created_by_admin_id
    WHERE a.id = :id
");
$attStmt->execute([':id' => $attemptId]);
$attempt = $attStmt->fetch();

if (!$attempt) {
    Response::error("Attempt record not found.", "ATTEMPT_NOT_FOUND", 404);
}

// Security: If student, verify attempt belongs to current user
if ($user['role'] === ROLE_STUDENT && (int)$attempt['student_id'] !== $user['id']) {
    Response::error("Access denied. You can only view your own results.", "UNAUTHORIZED_RESULT_ACCESS", 403);
}

$isPublished = ((int)$attempt['is_result_published'] === 1) || (($attempt['result_mode'] ?? 'MANUAL') === 'INSTANT' && in_array($attempt['status'], ['SUBMITTED', 'TIMED_OUT'], true));

// Students cannot view unpublished results. (Admin can always view).
// Results have not been published for this test yet.
if ($user['role'] === ROLE_STUDENT && !$isPublished) {
    Response::success("Attempt submitted", [
        'is_published'     => false,
        'attempt_id'       => (int)$attempt['attempt_id'],
        'test_id'          => (int)$attempt['test_id'],
        'title'            => $attempt['title'],
        'subject'          => $attempt['subject'],
        'status'           => $attempt['status'],
        'submission_time'  => $attempt['submission_time'] ?? '',
        'duration_minutes' => (int)$attempt['duration_minutes'],
        'total_questions'  => (int)$attempt['total_questions'],
        'message'          => "Your assessment was submitted successfully. Results will be available after the administrator publishes them."
    ]);
}

// -------------------------------------------------------------
// Published Results (or Admin Inspection): Include full breakdown
// -------------------------------------------------------------
$qStmt = $pdo->prepare("
    SELECT q.id as question_id, q.question_type, q.question_text, q.explanation,
           tq.marks, tq.question_order,
           aa.selected_option_ids, aa.is_answered, aa.is_correct, aa.marks_awarded
    FROM test_questions tq
    JOIN questions q ON q.id = tq.question_id
    LEFT JOIN attempt_answers aa ON aa.question_id = q.id AND aa.attempt_id = :attempt_id
    WHERE tq.test_id = :test_id
    ORDER BY tq.question_order ASC
");
$qStmt->execute([
    ':attempt_id' => $attemptId,
    ':test_id'    => $attempt['test_id']
]);
$questionRows = $qStmt->fetchAll();

// Fetch options with is_correct (now permitted because results are published)
$optStmt = $pdo->prepare("
    SELECT qo.id as option_id, qo.question_id, qo.option_text, qo.option_order, qo.is_correct
    FROM question_options qo
    JOIN test_questions tq ON tq.question_id = qo.question_id
    WHERE tq.test_id = :test_id
    ORDER BY qo.question_id ASC, qo.option_order ASC
");
$optStmt->execute([':test_id' => $attempt['test_id']]);
$optionsByQ = [];
while ($opt = $optStmt->fetch()) {
    $qid = (int)$opt['question_id'];
    $optionsByQ[$qid][] = [
        'option_id'    => (int)$opt['option_id'],
        'option_text'  => $opt['option_text'],
        'option_order' => (int)$opt['option_order'],
        'is_correct'   => (bool)$opt['is_correct']
    ];
}

$reviewQuestions = [];
foreach ($questionRows as $qr) {
    $qid = (int)$qr['question_id'];
    $selected = !empty($qr['selected_option_ids']) ? json_decode($qr['selected_option_ids'], true) : [];

    $reviewQuestions[] = [
        'question_id'         => $qid,
        'question_order'      => (int)$qr['question_order'],
        'question_type'       => $qr['question_type'],
        'question_text'       => $qr['question_text'],
        'explanation'         => $qr['explanation'],
        'marks'               => (float)$qr['marks'],
        'negative_marks'      => (float)($attempt['negative_mark_per_question'] ?? 0.00),
        'selected_option_ids' => is_array($selected) ? array_map('intval', $selected) : [],
        'is_answered'         => (bool)$qr['is_answered'],
        'is_correct'          => $qr['is_correct'] !== null ? (bool)$qr['is_correct'] : false,
        'marks_awarded'       => $qr['marks_awarded'] !== null ? (float)$qr['marks_awarded'] : 0.00,
        'options'             => $optionsByQ[$qid] ?? []
    ];
}

Response::success("Results retrieved", [
    'is_published'       => true,
    'attempt_id'         => (int)$attempt['attempt_id'],
    'test_id'            => (int)$attempt['test_id'],
    'title'              => $attempt['title'],
    'subject'            => $attempt['subject'],
    'student_id'         => (int)$attempt['student_id'],
    'student_name'       => trim($attempt['first_name'] . ' ' . $attempt['last_name']),
    'student_email'      => $attempt['email'],
    'student_mobile'     => $attempt['mobile_number'] ?? '',
    'student_class'      => $attempt['class_name'] ?? 'General',
    'class_name'         => $attempt['class_name'] ?? 'General',
    'schedule_mode'      => $attempt['schedule_mode'] ?? 'FLEXIBLE',
    'start_time'         => $attempt['start_time'] ?? '',
    'end_time'           => $attempt['end_time'] ?? '',
    'test_status'        => $attempt['test_status'] ?? '',
    'created_by'         => trim(($attempt['creator_first'] ?? '') . ' ' . ($attempt['creator_last'] ?? '')),
    'duration_minutes'   => (int)$attempt['duration_minutes'],
    'status'             => $attempt['status'],
    'server_start_time'  => $attempt['server_start_time'] ?? '',
    'submission_time'    => $attempt['submission_time'] ?? '',
    'time_taken_seconds' => (int)$attempt['time_taken_seconds'],
    'total_questions'    => (int)$attempt['total_questions'],
    'answered_count'     => (int)$attempt['answered_count'],
    'correct_count'      => (int)$attempt['correct_count'],
    'wrong_count'        => (int)$attempt['wrong_count'],
    'unanswered_count'   => (int)$attempt['unanswered_count'],
    'total_marks'        => (float)$attempt['total_marks'],
    'score'              => (float)$attempt['score'],
    'percentage'         => (float)$attempt['percentage'],
    'questions_review'   => $reviewQuestions
]);
