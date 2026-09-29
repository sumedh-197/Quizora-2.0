<?php
/**
 * Student Dashboard API
 * GET /api/student/dashboard.php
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

// 1. Available Tests count (Assigned, Published, Not Attempted yet, Not Expired)
$availStmt = $pdo->prepare("
    SELECT COUNT(t.id)
    FROM test_assignments ta
    JOIN tests t ON t.id = ta.test_id
    LEFT JOIN test_attempts a ON a.test_id = t.id AND a.student_id = :att_student_id
    WHERE ta.student_id = :assign_student_id
      AND t.status = 'PUBLISHED'
      AND a.id IS NULL
      AND (
          (t.schedule_mode = 'FIXED' AND t.end_time > NOW())
          OR (t.schedule_mode = 'FLEXIBLE' AND t.end_time > NOW())
      )
");
$availStmt->execute([
    ':att_student_id'    => $studentId,
    ':assign_student_id' => $studentId
]);
$availableCount = (int)$availStmt->fetchColumn();

// 2. Active in-progress test
$activeStmt = $pdo->prepare("
    SELECT a.id as attempt_id, a.test_id, a.server_deadline, t.title, t.subject, t.duration_minutes
    FROM test_attempts a
    JOIN tests t ON t.id = a.test_id
    WHERE a.student_id = :student_id AND a.status = 'IN_PROGRESS'
    ORDER BY a.id DESC
    LIMIT 1
");
$activeStmt->execute([':student_id' => $studentId]);
$activeAttempt = $activeStmt->fetch();

// 3. Completed tests count
$compStmt = $pdo->prepare("
    SELECT COUNT(id) FROM test_attempts
    WHERE student_id = :student_id AND status IN ('SUBMITTED', 'TIMED_OUT')
");
$compStmt->execute([':student_id' => $studentId]);
$completedCount = (int)$compStmt->fetchColumn();

// 4. Unread notifications count
$notifStmt = $pdo->prepare("
    SELECT COUNT(id) FROM user_notifications
    WHERE user_id = :student_id AND is_read = 0
");
$notifStmt->execute([':student_id' => $studentId]);
$unreadNotifCount = (int)$notifStmt->fetchColumn();

// 5. Recent 3 tests summary
$recentStmt = $pdo->prepare("
    SELECT a.id as attempt_id, a.test_id, a.status, a.submission_time, a.score, a.total_marks,
           a.percentage, t.title, t.subject, t.is_result_published
    FROM test_attempts a
    JOIN tests t ON t.id = a.test_id
    WHERE a.student_id = :student_id AND a.status IN ('SUBMITTED', 'TIMED_OUT')
    ORDER BY a.submission_time DESC
    LIMIT 3
");
$recentStmt->execute([':student_id' => $studentId]);
$recentAttempts = [];
while ($row = $recentStmt->fetch()) {
    $isPub = (int)$row['is_result_published'] === 1;
    $recentAttempts[] = [
        'attempt_id'          => (int)$row['attempt_id'],
        'test_id'             => (int)$row['test_id'],
        'title'               => $row['title'],
        'subject'             => $row['subject'],
        'status'              => $row['status'],
        'submission_time'     => $row['submission_time'],
        'is_result_published' => $isPub,
        // Suppress scores if results not published
        'score'               => $isPub ? (float)$row['score'] : null,
        'percentage'          => $isPub ? (float)$row['percentage'] : null,
        'total_marks'         => $isPub ? (float)$row['total_marks'] : null
    ];
}

Response::success("Student dashboard retrieved", [
    'student' => [
        'name'       => trim($student['first_name'] . ' ' . $student['last_name']),
        'email'      => $student['email'],
        'class_name' => $student['class_name'] ?? 'Assigned Class'
    ],
    'stats' => [
        'available_tests_count' => $availableCount,
        'completed_tests_count' => $completedCount,
        'unread_notifications'  => $unreadNotifCount
    ],
    'active_test'     => $activeAttempt ?: null,
    'recent_attempts' => $recentAttempts
]);
