<?php
/**
 * Student Test History API
 * GET /api/student/history.php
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
    SELECT a.id as attempt_id, a.test_id, a.status, a.server_start_time, a.submission_time,
           a.time_taken_seconds, a.total_questions, a.answered_count, a.correct_count,
           a.wrong_count, a.unanswered_count, a.score, a.percentage,
           t.title, t.subject, t.duration_minutes,
           COALESCE(t.total_marks, a.total_marks, 0.0) as test_total_marks,
           COALESCE(NULLIF(a.total_questions, 0), (SELECT COUNT(id) FROM test_questions WHERE test_id = t.id), 0) as test_question_count,
           t.is_result_published, t.result_mode
    FROM test_attempts a
    JOIN tests t ON t.id = a.test_id
    WHERE a.student_id = :student_id AND a.status IN ('SUBMITTED', 'TIMED_OUT')
    ORDER BY a.submission_time DESC, a.id DESC
");
$stmt->execute([':student_id' => $studentId]);
$attempts = $stmt->fetchAll();

$results = [];
foreach ($attempts as $row) {
    $isPub = ((int)$row['is_result_published'] === 1) || (($row['result_mode'] ?? 'MANUAL') === 'INSTANT');
    $qCount = !empty($row['total_questions']) ? (int)$row['total_questions'] : (int)$row['test_question_count'];
    if ($qCount <= 0 && !empty($row['test_question_count'])) {
        $qCount = (int)$row['test_question_count'];
    }
    $tMarks = (float)$row['test_total_marks'];

    $results[] = [
        'attempt_id'          => (int)$row['attempt_id'],
        'test_id'             => (int)$row['test_id'],
        'title'               => $row['title'],
        'subject'             => $row['subject'],
        'duration_minutes'    => (int)$row['duration_minutes'],
        'status'              => $row['status'],
        'submission_time'     => $row['submission_time'],
        'time_taken_seconds'  => (int)$row['time_taken_seconds'],
        'is_result_published' => $isPub,
        'total_questions'     => $qCount,
        'question_count'      => $qCount,
        'total_marks'         => $tMarks,
        // Suppress private grade specifics if results not published
        'score'               => $isPub ? (float)$row['score'] : null,
        'percentage'          => $isPub ? (float)$row['percentage'] : null,
        'correct_count'       => $isPub ? (int)$row['correct_count'] : null,
        'wrong_count'         => $isPub ? (int)$row['wrong_count'] : null,
        'unanswered_count'    => $isPub ? (int)$row['unanswered_count'] : null
    ];
}

Response::success("Attempt history retrieved", ['history' => $results]);
