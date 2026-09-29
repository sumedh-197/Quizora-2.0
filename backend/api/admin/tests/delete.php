<?php
/**
 * Admin Delete Test API
 * POST /api/admin/tests/delete.php
 *
 * Prohibits deleting tests that already have student attempts.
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

Validator::requireFields($input, ['test_id']);
$testId = (int)$input['test_id'];

$pdo = Database::getConnection();

// Check test exists and status
$testStmt = $pdo->prepare("SELECT id, status, start_time, end_time FROM tests WHERE id = :id");
$testStmt->execute([':id' => $testId]);
$test = $testStmt->fetch();
if (!$test) {
    Response::error("Test not found.", "TEST_NOT_FOUND", 404);
}

// Only DRAFT tests can be deleted
if ($test['status'] !== 'DRAFT') {
    Response::error("Only DRAFT tests can be deleted. Published, live, or completed tests cannot be deleted.", "ONLY_DRAFT_CAN_BE_DELETED", 403);
}

// Check if attempts exist
$attCheck = $pdo->prepare("SELECT COUNT(id) FROM test_attempts WHERE test_id = :id");
$attCheck->execute([':id' => $testId]);
if ((int)$attCheck->fetchColumn() > 0) {
    Response::error("Cannot delete test: Student submission records exist.", "HAS_ATTEMPTS", 409);
}

$delStmt = $pdo->prepare("DELETE FROM tests WHERE id = :id");
$delStmt->execute([':id' => $testId]);

ActivityLogger::log($admin['id'], 'TEST_DELETED', 'TEST', $testId);

Response::success("Test and associated assignment links deleted successfully.");
