<?php
/**
 * Admin Create Test API
 * POST /api/admin/tests/create.php
 *
 * NO PASSING MARKS FIELD.
 * Fixed schedule: end_time = start_time + duration_minutes.
 * Flexible schedule: end_time explicitly provided.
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

Validator::requireFields($input, [
    'title',
    'subject'
]);

$title = trim((string)$input['title']);
$description = isset($input['description']) ? trim((string)$input['description']) : null;
$subject = trim((string)$input['subject']);
$scheduleMode = isset($input['schedule_mode']) && trim((string)$input['schedule_mode']) !== ''
    ? strtoupper(trim((string)$input['schedule_mode']))
    : SCHEDULE_FIXED;
$durationMinutes = isset($input['duration_minutes']) && (int)$input['duration_minutes'] > 0
    ? (int)$input['duration_minutes']
    : 60;
$negativeMark = isset($input['negative_mark_per_question']) ? max(0.0, (float)$input['negative_mark_per_question']) : 0.00;
$resultMode = isset($input['result_mode']) ? strtoupper(trim((string)$input['result_mode'])) : 'MANUAL';

if (!in_array($resultMode, ['INSTANT', 'MANUAL'], true)) {
    Response::error("Invalid result_mode. Must be INSTANT or MANUAL.", "INVALID_RESULT_MODE", 422);
}

if (!in_array($scheduleMode, [SCHEDULE_FIXED, SCHEDULE_FLEXIBLE], true)) {
    Response::error("Invalid schedule mode. Must be FIXED or FLEXIBLE.", "INVALID_SCHEDULE_MODE", 422);
}

if ($durationMinutes <= 0 || $durationMinutes > 1440) {
    Response::error("Duration must be between 1 and 1440 minutes.", "INVALID_DURATION", 422);
}

$startTimeStr = isset($input['start_time']) && trim((string)$input['start_time']) !== ''
    ? trim((string)$input['start_time'])
    : date('Y-m-d H:i:s', strtotime('+1 day 10:00:00'));

$startSec = strtotime($startTimeStr);
if ($startSec === false) {
    Response::error("Invalid start time format. Use YYYY-MM-DD HH:MM:SS.", "INVALID_DATETIME", 422);
}

if ($scheduleMode === SCHEDULE_FIXED) {
    // Calculated server-side
    $endSec = $startSec + ($durationMinutes * 60);
    $endTimeStr = date('Y-m-d H:i:s', $endSec);
} else {
    // Flexible mode requires end_time
    if (!isset($input['end_time']) || trim((string)$input['end_time']) === '') {
        Response::error("Flexible schedule requires an end_time window.", "MISSING_END_TIME", 422);
    }
    $endTimeStr = trim((string)$input['end_time']);
    $endSec = strtotime($endTimeStr);
    if ($endSec === false || $endSec <= $startSec) {
        Response::error("End time must be later than start time.", "INVALID_END_TIME", 422);
    }
    if (($endSec - $startSec) < ($durationMinutes * 60)) {
        Response::error("Availability window must be at least as long as the test duration.", "WINDOW_TOO_SHORT", 422);
    }
}

$pdo = Database::getConnection();

$stmt = $pdo->prepare("
    INSERT INTO tests (
        title, description, subject, schedule_mode, start_time, end_time,
        duration_minutes, total_marks, negative_mark_per_question,
        result_mode, is_result_published, status, created_by_admin_id
    ) VALUES (
        :title, :description, :subject, :schedule_mode, :start_time, :end_time,
        :duration_minutes, 0.00, :negative_mark,
        :result_mode, 0, 'DRAFT', :created_by
    )
");

$stmt->execute([
    ':title'            => $title,
    ':description'      => $description,
    ':subject'          => $subject,
    ':schedule_mode'    => $scheduleMode,
    ':start_time'       => date('Y-m-d H:i:s', $startSec),
    ':end_time'         => $endTimeStr,
    ':duration_minutes' => $durationMinutes,
    ':negative_mark'    => $negativeMark,
    ':result_mode'      => $resultMode,
    ':created_by'       => $admin['id']
]);

$testId = (int)$pdo->lastInsertId();

ActivityLogger::log($admin['id'], 'TEST_CREATED', 'TEST', $testId, [
    'title'         => $title,
    'schedule_mode' => $scheduleMode
]);

Response::success("Test draft created successfully", ['test_id' => $testId], 201);
