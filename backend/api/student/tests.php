<?php
/**
 * Student Tests List API
 * GET /api/student/tests.php
 *
 * Retrieves only tests assigned to the authenticated student in test_assignments.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$student = RoleMiddleware::requireStudent();
$studentId = $student['id'];
$pdo = Database::getConnection();

$stmt = $pdo->prepare("
    SELECT t.id, t.title, t.description, t.subject, t.schedule_mode,
           t.start_time, t.end_time, t.duration_minutes, t.total_marks,
           t.negative_mark_per_question, t.is_result_published, t.result_mode,
           COALESCE(NULLIF((SELECT COUNT(id) FROM test_questions WHERE test_id = t.id), 0), NULLIF(a.total_questions, 0), 0) as question_count,
           a.id as attempt_id, a.status as attempt_status, a.score, a.percentage, a.server_deadline,
           a.total_questions as attempt_total_questions
    FROM test_assignments ta
    JOIN tests t ON t.id = ta.test_id
    LEFT JOIN test_attempts a ON a.test_id = t.id AND a.student_id = :att_student_id
    WHERE ta.student_id = :assign_student_id AND t.status = 'PUBLISHED'
    ORDER BY t.start_time DESC
");
$stmt->execute([
    ':att_student_id'    => $studentId,
    ':assign_student_id' => $studentId
]);
$rows = $stmt->fetchAll();

$availableTests = [];
$completedTests = [];
$now = date('Y-m-d H:i:s');

foreach ($rows as $row) {
    $hasAttempt = !empty($row['attempt_id']);
    $attemptStatus = $row['attempt_status'] ?? null;
    $isPub = ((int)$row['is_result_published'] === 1) || (($row['result_mode'] ?? 'MANUAL') === 'INSTANT');
    $canResume = ($attemptStatus === 'IN_PROGRESS' && ($row['server_deadline'] ?? '') > $now);

    $item = [
        'id'                         => (int)$row['id'],
        'title'                      => $row['title'],
        'description'                => $row['description'],
        'subject'                    => $row['subject'],
        'schedule_mode'              => $row['schedule_mode'],
        'start_time'                 => $row['start_time'],
        'end_time'                   => $row['end_time'],
        'duration_minutes'           => (int)$row['duration_minutes'],
        'total_marks'                => (float)$row['total_marks'],
        'negative_mark_per_question' => (float)$row['negative_mark_per_question'],
        'question_count'             => ((int)$row['question_count'] > 0 ? (int)$row['question_count'] : (!empty($row['attempt_total_questions']) ? (int)$row['attempt_total_questions'] : 0)),
        'total_questions'            => ((int)$row['question_count'] > 0 ? (int)$row['question_count'] : (!empty($row['attempt_total_questions']) ? (int)$row['attempt_total_questions'] : 0)),
        'is_result_published'        => $isPub,
        'has_attempt'                => $hasAttempt,
        'attempt_status'             => $attemptStatus,
        'attempt_id'                 => $hasAttempt ? (int)$row['attempt_id'] : null,
        'can_resume'                 => $canResume,
        // Suppress score if not published
        'score'                      => ($hasAttempt && $isPub && $row['score'] !== null) ? (float)$row['score'] : null,
        'percentage'                 => ($hasAttempt && $isPub && $row['percentage'] !== null) ? (float)$row['percentage'] : null
    ];

    if ($attemptStatus === 'SUBMITTED' || $attemptStatus === 'TIMED_OUT') {
        $completedTests[] = $item;
    } else {
        // Evaluate eligibility based on schedule
        $isUpcoming = ($row['start_time'] > $now);
        $isExpired = ($row['end_time'] < $now);
        $canStart = (!$isUpcoming && !$isExpired && !$hasAttempt);

        $item['is_upcoming'] = $isUpcoming;
        $item['is_expired'] = $isExpired;
        $item['can_start'] = $canStart;
        $availableTests[] = $item;
    }
}

Response::success("Assigned tests retrieved", [
    'available_tests' => $availableTests,
    'completed_tests' => $completedTests
]);
