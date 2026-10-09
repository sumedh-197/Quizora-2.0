<?php
/**
 * Admin Test Attempts & Results Overview API
 * GET /api/admin/tests/attempts.php?test_id={id}
 *
 * Provides authoritative administrative view of all student attempts and scores.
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

// Fetch test metadata
$testStmt = $pdo->prepare("SELECT id, title, subject, total_marks, result_mode, is_result_published, status FROM tests WHERE id = :id");
$testStmt->execute([':id' => $testId]);
$test = $testStmt->fetch();

if (!$test) {
    Response::error("Test not found.", "TEST_NOT_FOUND", 404);
}

// Fetch all assigned students and attempts for this test
$attStmt = $pdo->prepare("
    SELECT COALESCE(a.id, 0) as attempt_id,
           COALESCE(a.status, 'NOT_ATTEMPTED') as status,
           COALESCE(a.server_start_time, '') as server_start_time,
           COALESCE(a.submission_time, '') as submission_time,
           COALESCE(a.time_taken_seconds, 0) as time_taken_seconds,
           COALESCE(a.total_questions, (SELECT COUNT(id) FROM test_questions WHERE test_id = :tid1)) as total_questions,
           COALESCE(a.answered_count, 0) as answered_count,
           COALESCE(a.correct_count, 0) as correct_count,
           COALESCE(a.wrong_count, 0) as wrong_count,
           COALESCE(a.unanswered_count, (SELECT COUNT(id) FROM test_questions WHERE test_id = :tid2)) as unanswered_count,
           COALESCE(a.total_marks, :tmarks) as total_marks,
           a.score, a.percentage,
           u.id as student_id, u.first_name, u.middle_name, u.last_name, u.email,
           c.class_name
    FROM (
        SELECT student_id, test_id FROM test_assignments WHERE test_id = :tid3
        UNION
        SELECT student_id, test_id FROM test_attempts WHERE test_id = :tid4
    ) assigned_all
    JOIN users u ON u.id = assigned_all.student_id
    LEFT JOIN test_attempts a ON a.test_id = assigned_all.test_id AND a.student_id = assigned_all.student_id
    LEFT JOIN classes c ON c.id = u.class_id
    ORDER BY 
        CASE 
            WHEN a.status = 'SUBMITTED' THEN 1
            WHEN a.status = 'TIMED_OUT' THEN 2
            WHEN a.status = 'IN_PROGRESS' THEN 3
            ELSE 4
        END ASC,
        a.score DESC, u.first_name ASC
");
$attStmt->execute([
    ':tid1'   => $testId,
    ':tid2'   => $testId,
    ':tmarks' => (float)$test['total_marks'],
    ':tid3'   => $testId,
    ':tid4'   => $testId
]);
$attempts = $attStmt->fetchAll();

$totalAssigned = count($attempts);
$attemptedCount = 0;
$completedCount = 0;
$inProgressCount = 0;
$notAttemptedCount = 0;

$completedScores = [];

foreach ($attempts as $att) {
    $st = $att['status'] ?? '';
    if ($st === 'NOT_ATTEMPTED') {
        $notAttemptedCount++;
    } else {
        $attemptedCount++;
        if ($st === 'IN_PROGRESS') {
            $inProgressCount++;
        } else if (in_array($st, ['SUBMITTED', 'TIMED_OUT'], true)) {
            $completedCount++;
            if ($att['score'] !== null) {
                $completedScores[] = (float)$att['score'];
            }
        }
    }
}

$highestScore = !empty($completedScores) ? max($completedScores) : 0.0;
$lowestScore = !empty($completedScores) ? min($completedScores) : 0.0;
$avgScore = !empty($completedScores) ? round(array_sum($completedScores) / count($completedScores), 2) : 0.0;
$completionRate = $totalAssigned > 0 ? round(($completedCount / $totalAssigned) * 100, 1) : 0.0;

// Compute competition ranking for completed attempts ("1224" tied ranking)
$scoreMap = [];
foreach ($attempts as $idx => $att) {
    if (in_array($att['status'], ['SUBMITTED', 'TIMED_OUT'], true) && $att['score'] !== null) {
        $scoreMap[$idx] = (float)$att['score'];
    }
}
arsort($scoreMap);

$ranks = [];
$curRank = 1;
$prevScore = null;
$tiedCount = 0;

foreach ($scoreMap as $idx => $sc) {
    if ($prevScore !== null && $sc < $prevScore) {
        $curRank += $tiedCount;
        $tiedCount = 0;
    }
    $ranks[$idx] = $curRank;
    $tiedCount++;
    $prevScore = $sc;
}

$isResultPublished = (bool)$test['is_result_published'];
$formattedAttempts = [];
foreach ($attempts as $idx => $a) {
    $fullName = trim($a['first_name'] . ' ' . (!empty($a['middle_name']) ? $a['middle_name'] . ' ' : '') . $a['last_name']);
    $rank = $ranks[$idx] ?? null;
    $formattedAttempts[] = [
        'attempt_id'          => (int)$a['attempt_id'],
        'student_id'          => (int)$a['student_id'],
        'first_name'          => $a['first_name'],
        'middle_name'         => $a['middle_name'] ?? null,
        'last_name'           => $a['last_name'],
        'full_name'           => $fullName,
        'student_name'        => $fullName,
        'email'               => $a['email'],
        'class_name'          => $a['class_name'] ?: 'Not Assigned',
        'status'              => $a['status'],
        'attempt_status'      => $a['status'],
        'server_start_time'   => $a['server_start_time'],
        'submission_time'     => $a['submission_time'],
        'time_taken_seconds'  => (int)$a['time_taken_seconds'],
        'total_questions'     => (int)$a['total_questions'],
        'answered_count'      => (int)$a['answered_count'],
        'correct_count'       => (int)$a['correct_count'],
        'wrong_count'         => (int)$a['wrong_count'],
        'unanswered_count'    => (int)$a['unanswered_count'],
        'total_marks'         => (float)$a['total_marks'],
        'score'               => $a['score'] !== null ? (float)$a['score'] : null,
        'percentage'          => $a['percentage'] !== null ? (float)$a['percentage'] : null,
        'rank'                => $rank,
        'is_result_published' => $isResultPublished
    ];
}

Response::success("Test attempts retrieved", [
    'test' => [
        'id'                  => (int)$test['id'],
        'title'               => $test['title'],
        'subject'             => $test['subject'],
        'total_marks'         => (float)$test['total_marks'],
        'result_mode'         => $test['result_mode'] ?? 'MANUAL',
        'status'              => $test['status'] ?? 'DRAFT',
        'is_result_published' => $isResultPublished
    ],
    'stats' => [
        'assigned_students'      => $totalAssigned,
        'attempted_students'     => $attemptedCount,
        'completed_students'     => $completedCount,
        'in_progress_students'   => $inProgressCount,
        'not_attempted_students' => $notAttemptedCount,
        'highest_score'          => (float)$highestScore,
        'lowest_score'           => (float)$lowestScore,
        'average_score'          => (float)$avgScore,
        'completion_rate'        => (float)$completionRate
    ],
    'attempts' => $formattedAttempts
]);
