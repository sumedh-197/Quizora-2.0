<?php
/**
 * Admin Publish Test Results API
 * POST /api/admin/tests/publish_results.php
 *
 * Toggles is_result_published. When published, triggers notification to students.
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
$publish = isset($input['publish']) ? (filter_var($input['publish'], FILTER_VALIDATE_BOOLEAN, FILTER_NULL_ON_FAILURE) ?? false) : true;

$pdo = Database::getConnection();

// Compulsory PIN verification to publish results
if ($publish) {
    PinVerifier::verifyAdminPin($pdo, (int)$admin['id'], $input['pin'] ?? null, 'PUBLISH_RESULTS');
}

$testStmt = $pdo->prepare("SELECT id, title, subject, is_result_published FROM tests WHERE id = :id");
$testStmt->execute([':id' => $testId]);
$test = $testStmt->fetch();

if (!$test) {
    Response::error("Test not found.", "TEST_NOT_FOUND", 404);
}

$alreadyPublished = ((int)$test['is_result_published'] === 1);

$pdo->beginTransaction();

try {
    $updateStmt = $pdo->prepare("UPDATE tests SET is_result_published = :pub WHERE id = :id");
    $updateStmt->execute([
        ':pub' => $publish ? 1 : 0,
        ':id'  => $testId
    ]);

    // Send notification only if transitioning from unpublished to published
    if ($publish && !$alreadyPublished) {
        // Send notification to students who attempted this test
        $notifStmt = $pdo->prepare("
            INSERT INTO notifications (title, message, category, target_role, created_by_admin_id)
            VALUES (:title, :message, 'RESULT', 'STUDENT', :admin_id)
        ");
        $notifStmt->execute([
            ':title'    => "Results Published: " . $test['title'],
            ':message'  => "Official results and score evaluation for '{$test['title']}' are now available in your results portal.",
            ':admin_id' => $admin['id']
        ]);
        $notifId = (int)$pdo->lastInsertId();

        $userNotifStmt = $pdo->prepare("
            INSERT INTO user_notifications (user_id, notification_id, is_read)
            SELECT DISTINCT student_id, :nid, 0
            FROM test_attempts
            WHERE test_id = :tid
        ");
        $userNotifStmt->execute([':nid' => $notifId, ':tid' => $testId]);
    }

    $pdo->commit();

    // Dispatch FCM push notifications to students who attempted this test
    if ($publish && !$alreadyPublished) {
        FcmSender::sendToTestAttemptStudents(
            $testId,
            "Results Published: " . $test['title'],
            "Official results and score evaluation for '{$test['title']}' are now available in your results portal.",
            [
                'category'      => 'RESULT',
                'target_screen' => 'test_result',
                'test_id'       => (string)$testId
            ]
        );
    }

    ActivityLogger::log($admin['id'], $publish ? 'RESULTS_PUBLISHED' : 'RESULTS_UNPUBLISHED', 'TEST', $testId);

    Response::success(
        $publish ? "Results published successfully. Students can now view their scores." : "Results unpublished.",
        ['test_id' => $testId, 'is_result_published' => $publish]
    );
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Publish results error: " . $e->getMessage());
    Response::error("Failed to update result publication status.", "PUBLISH_RESULTS_FAILED", 500);
}
