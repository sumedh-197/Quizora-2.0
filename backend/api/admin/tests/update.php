<?php
/**
 * Admin Update Test API
 * POST /api/admin/tests/update.php
 *
 * Updates test metadata. Only permitted while test is in DRAFT or not yet attempted.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$input = Response::getJsonInput();

Validator::requireFields($input, ['test_id', 'title', 'subject', 'duration_minutes']);
$testId = (int)$input['test_id'];

$pdo = Database::getConnection();

// Check test exists and attempt status
$checkStmt = $pdo->prepare("
    SELECT t.*, COUNT(a.id) as attempt_count
    FROM tests t
    LEFT JOIN test_attempts a ON a.test_id = t.id
    WHERE t.id = :id
    GROUP BY t.id
");
$checkStmt->execute([':id' => $testId]);
$test = $checkStmt->fetch();

if (!$test) {
    Response::error("Test not found.", "TEST_NOT_FOUND", 404);
}

if ($test['status'] !== 'DRAFT') {
    Response::error("Cannot modify configuration of a {$test['status']} test. Only DRAFT tests can be edited.", "TEST_CONFIGURATION_LOCKED", 403);
}

$title = trim((string)$input['title']);
$description = isset($input['description']) ? trim((string)$input['description']) : null;
$subject = trim((string)$input['subject']);
$durationMinutes = (int)$input['duration_minutes'];
$negativeMark = isset($input['negative_mark_per_question']) ? max(0.0, (float)$input['negative_mark_per_question']) : (float)$test['negative_mark_per_question'];
$resultMode = isset($input['result_mode']) ? strtoupper(trim((string)$input['result_mode'])) : ($test['result_mode'] ?? 'MANUAL');

if (!in_array($resultMode, ['INSTANT', 'MANUAL'], true)) {
    Response::error("Invalid result_mode. Must be INSTANT or MANUAL.", "INVALID_RESULT_MODE", 422);
}

$startTimeStr = isset($input['start_time']) ? trim((string)$input['start_time']) : $test['start_time'];
$startSec = strtotime($startTimeStr);
if ($startSec === false) {
    Response::error("Invalid start time format.", "INVALID_DATETIME", 422);
}

$scheduleMode = isset($input['schedule_mode']) && in_array(strtoupper(trim((string)$input['schedule_mode'])), [SCHEDULE_FIXED, SCHEDULE_FLEXIBLE], true)
    ? strtoupper(trim((string)$input['schedule_mode']))
    : $test['schedule_mode'];

if ($scheduleMode === SCHEDULE_FIXED) {
    // Automatically calculate end time for FIXED mode. End cannot be manually overridden.
    $endTimeStr = date('Y-m-d H:i:s', $startSec + ($durationMinutes * 60));
} else {
    // FLEXIBLE mode: duration must fit inside availability window
    $endTimeStr = isset($input['end_time']) ? trim((string)$input['end_time']) : $test['end_time'];
    $endSec = strtotime($endTimeStr);
    if ($endSec === false || $endSec <= $startSec) {
        Response::error("End time must be after start time.", "INVALID_SCHEDULE", 422);
    }
    if (($endSec - $startSec) < ($durationMinutes * 60)) {
        Response::error("Availability window must be at least as long as the test duration.", "WINDOW_TOO_SHORT", 422);
    }
}

$updateStmt = $pdo->prepare("
    UPDATE tests
    SET title = :title,
        description = :description,
        subject = :subject,
        schedule_mode = :schedule_mode,
        start_time = :start_time,
        end_time = :end_time,
        duration_minutes = :duration_minutes,
        negative_mark_per_question = :negative_mark,
        result_mode = :result_mode
    WHERE id = :id
");

$updateStmt->execute([
    ':title'            => $title,
    ':description'      => $description,
    ':subject'          => $subject,
    ':schedule_mode'    => $scheduleMode,
    ':start_time'       => date('Y-m-d H:i:s', $startSec),
    ':end_time'         => $endTimeStr,
    ':duration_minutes' => $durationMinutes,
    ':negative_mark'    => $negativeMark,
    ':result_mode'      => $resultMode,
    ':id'               => $testId
]);

ActivityLogger::log($admin['id'], 'TEST_UPDATED', 'TEST', $testId, [
    'title' => $title
]);

Response::success("Test details updated successfully.");
