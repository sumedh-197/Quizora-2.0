<?php
/**
 * Admin Publish Test API
 * POST /api/admin/tests/publish.php
 *
 * Enforces pre-conditions before publishing:
 * 1. At least 1 question linked.
 * 2. At least 1 eligible student assigned.
 * 3. Valid future/current schedule.
 * Recomputes and freezes test.total_marks.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../helpers/activity_logger.php';
require_once __DIR__ . '/../../../helpers/pin_verifier.php';
require_once __DIR__ . '/../../../helpers/fcm_sender.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$input = Response::getJsonInput();

Validator::requireFields($input, ['test_id']);
$testId = (int)$input['test_id'];

$pdo = Database::getConnection();

// Compulsory PIN verification to publish assessment
PinVerifier::verifyAdminPin($pdo, (int)$admin['id'], $input['pin'] ?? null, 'PUBLISH_TEST');

$testStmt = $pdo->prepare("SELECT * FROM tests WHERE id = :id");
$testStmt->execute([':id' => $testId]);
$test = $testStmt->fetch();

if (!$test) {
    Response::error("Test not found.", "TEST_NOT_FOUND", 404);
}

if ($test['status'] === TEST_PUBLISHED) {
    Response::error("Test is already published.", "ALREADY_PUBLISHED", 400);
}

if ($test['status'] === TEST_COMPLETED || $test['status'] === TEST_ARCHIVED) {
    Response::error("Cannot publish test in {$test['status']} state.", "TEST_LOCKED", 403);
}

// 1. Question count and total marks sum
$qStmt = $pdo->prepare("
    SELECT COUNT(id) as q_count, COALESCE(SUM(marks), 0.00) as sum_marks
    FROM test_questions
    WHERE test_id = :id
");
$qStmt->execute([':id' => $testId]);
$qMeta = $qStmt->fetch();

if ((int)$qMeta['q_count'] === 0) {
    Response::error("Cannot publish test without questions. Please add questions first.", "NO_QUESTIONS", 400);
}

// 2. Assignment count
$aStmt = $pdo->prepare("SELECT COUNT(id) FROM test_assignments WHERE test_id = :id");
$aStmt->execute([':id' => $testId]);
$assignCount = (int)$aStmt->fetchColumn();

if ($assignCount === 0) {
    Response::error("Cannot publish test without student assignments. Please assign at least one student or class.", "NO_ASSIGNMENTS", 400);
}

// 3. Schedule sanity
if (strtotime($test['end_time']) < time()) {
    Response::error("Cannot publish test with an expired schedule end time.", "EXPIRED_SCHEDULE", 400);
}

$pdo->beginTransaction();

try {
    $updateStmt = $pdo->prepare("
        UPDATE tests
        SET status = 'PUBLISHED',
            total_marks = :total_marks
        WHERE id = :id
    ");
    $updateStmt->execute([
        ':total_marks' => (float)$qMeta['sum_marks'],
        ':id'          => $testId
    ]);

    // Create system notification for assigned students
    $notifStmt = $pdo->prepare("
        INSERT INTO notifications (title, message, category, target_role, created_by_admin_id)
        VALUES (:title, :message, 'TEST', 'STUDENT', :admin_id)
    ");
    $notifStmt->execute([
        ':title'    => "New Test Available: " . $test['title'],
        ':message'  => "A new assessment in {$test['subject']} has been scheduled. Check your dashboard for details.",
        ':admin_id' => $admin['id']
    ]);

    $notifId = (int)$pdo->lastInsertId();

    // Map notification to assigned students
    $userNotifStmt = $pdo->prepare("
        INSERT INTO user_notifications (user_id, notification_id, is_read)
        SELECT student_id, :nid, 0
        FROM test_assignments
        WHERE test_id = :tid
    ");
    $userNotifStmt->execute([':nid' => $notifId, ':tid' => $testId]);

    $pdo->commit();

    // Dispatch FCM push notifications to assigned students
    FcmSender::sendToTestAssignedStudents(
        $testId,
        "New Test Available: " . $test['title'],
        "A new assessment in {$test['subject']} has been scheduled. Check your dashboard for details.",
        [
            'category'      => 'TEST',
            'target_screen' => 'test_details',
            'test_id'       => (string)$testId
        ]
    );

    ActivityLogger::log($admin['id'], 'TEST_PUBLISHED', 'TEST', $testId, [
        'title'       => $test['title'],
        'total_marks' => $qMeta['sum_marks'],
        'questions'   => $qMeta['q_count']
    ]);

    Response::success("Test published successfully. Students have been notified.", [
        'test_id'          => $testId,
        'status'           => 'PUBLISHED',
        'total_marks'      => (float)$qMeta['sum_marks'],
        'question_count'   => (int)$qMeta['q_count'],
        'assigned_student_count' => $assignCount
    ]);
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Test publish error: " . $e->getMessage());
    Response::error("Failed to publish test.", "PUBLISH_FAILED", 500);
}
