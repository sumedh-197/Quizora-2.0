<?php
/**
 * Admin Dashboard API
 * GET /api/admin/dashboard.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

// Total Active Students
$totalStudents = (int)$pdo->query("SELECT COUNT(id) FROM users WHERE role = 'STUDENT' AND status = 'ACTIVE'")->fetchColumn();

// Pending Approvals
$pendingStudents = (int)$pdo->query("SELECT COUNT(id) FROM users WHERE role = 'STUDENT' AND approval_status = 'PENDING'")->fetchColumn();

// Total Tests
$totalTests = (int)$pdo->query("SELECT COUNT(id) FROM tests")->fetchColumn();

// Published Tests
$publishedTests = (int)$pdo->query("SELECT COUNT(id) FROM tests WHERE status = 'PUBLISHED'")->fetchColumn();

// Total Attempts
$totalAttempts = (int)$pdo->query("SELECT COUNT(id) FROM test_attempts WHERE status IN ('SUBMITTED', 'TIMED_OUT')")->fetchColumn();

// Unresolved Feedback
$unresolvedFeedback = (int)$pdo->query("SELECT COUNT(id) FROM feedbacks WHERE status = 'NEW'")->fetchColumn();

// Recent 5 Student Registrations
$recentStudentsStmt = $pdo->query("
    SELECT u.id, u.first_name, u.last_name, u.email, u.approval_status, u.created_at, c.class_name
    FROM users u
    LEFT JOIN classes c ON c.id = u.class_id
    WHERE u.role = 'STUDENT'
    ORDER BY u.created_at DESC
    LIMIT 5
");
$recentStudents = $recentStudentsStmt->fetchAll();

// Recent 5 Test Attempts
$recentAttemptsStmt = $pdo->query("
    SELECT a.id, a.test_id, a.submission_time, a.score, a.percentage, a.total_marks,
           t.title, u.first_name, u.last_name
    FROM test_attempts a
    JOIN tests t ON t.id = a.test_id
    JOIN users u ON u.id = a.student_id
    WHERE a.status IN ('SUBMITTED', 'TIMED_OUT')
    ORDER BY a.submission_time DESC
    LIMIT 5
");
$recentAttempts = $recentAttemptsStmt->fetchAll();

Response::success("Admin dashboard statistics retrieved", [
    'stats' => [
        'total_students'      => $totalStudents,
        'pending_approvals'   => $pendingStudents,
        'total_tests'         => $totalTests,
        'published_tests'     => $publishedTests,
        'total_attempts'      => $totalAttempts,
        'unresolved_feedback' => $unresolvedFeedback
    ],
    'recent_students' => $recentStudents,
    'recent_attempts' => $recentAttempts
]);
