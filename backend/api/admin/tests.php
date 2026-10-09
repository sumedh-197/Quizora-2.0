<?php
/**
 * Admin Tests List API
 * GET /api/admin/tests.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

$stmt = $pdo->query("
    SELECT t.id, t.title, t.description, t.subject, t.schedule_mode,
           t.start_time, t.end_time, t.duration_minutes, t.total_marks,
           t.negative_mark_per_question, t.result_mode, t.is_result_published, t.status,
           t.created_at,
           COUNT(DISTINCT tq.id) as question_count,
           COUNT(DISTINCT ta.student_id) as assigned_student_count,
           COUNT(DISTINCT att.id) as attempt_count,
           COUNT(DISTINCT CASE WHEN att.status IN ('SUBMITTED', 'TIMED_OUT') THEN att.id END) as completed_count,
           COUNT(DISTINCT CASE WHEN att.status = 'IN_PROGRESS' THEN att.id END) as in_progress_count
    FROM tests t
    LEFT JOIN test_questions tq ON tq.test_id = t.id
    LEFT JOIN test_assignments ta ON ta.test_id = t.id
    LEFT JOIN test_attempts att ON att.test_id = t.id
    GROUP BY t.id
    ORDER BY t.created_at DESC
");
$rows = $stmt->fetchAll();

$tests = [];
$now = date('Y-m-d H:i:s');
foreach ($rows as $row) {
    $rawStatus = strtoupper($row['status'] ?? 'DRAFT');
    $status = $rawStatus;
    if ($rawStatus === 'PUBLISHED') {
        if (!empty($row['end_time']) && $row['end_time'] < $now) {
            $status = 'COMPLETED';
        } else if (!empty($row['start_time']) && $row['start_time'] <= $now && (empty($row['end_time']) || $row['end_time'] >= $now)) {
            $status = 'LIVE';
        } else {
            $status = 'PUBLISHED';
        }
    } else if ($rawStatus === 'COMPLETED' || $rawStatus === 'ARCHIVED') {
        $status = 'COMPLETED';
    } else {
        $status = 'DRAFT';
    }

    $assigned = max((int)$row['assigned_student_count'], (int)$row['attempt_count']);
    $completed = (int)$row['completed_count'];
    $inProgress = (int)$row['in_progress_count'];
    $notAttempted = max(0, $assigned - ($completed + $inProgress));

    $tests[] = [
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
        'result_mode'                => $row['result_mode'] ?? 'MANUAL',
        'is_result_published'        => ((int)$row['is_result_published'] === 1),
        'status'                     => $status,
        'raw_status'                 => $rawStatus,
        'created_at'                 => $row['created_at'],
        'question_count'             => (int)$row['question_count'],
        'assigned_student_count'     => $assigned,
        'attempt_count'              => (int)$row['attempt_count'],
        'completed_count'            => $completed,
        'in_progress_count'          => $inProgress,
        'not_attempted_count'        => $notAttempted
    ];
}

Response::success("Tests retrieved", ['tests' => $tests]);
