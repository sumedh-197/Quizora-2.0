<?php
/**
 * Admin Delete Student Group API
 * POST or DELETE /api/admin/groups/delete.php
 *
 * Deletes student group without deleting students.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

$groupId = 0;
if (isset($_GET['group_id'])) {
    $groupId = (int)$_GET['group_id'];
} elseif (isset($_GET['id'])) {
    $groupId = (int)$_GET['id'];
} else {
    $input = Response::getJsonInput();
    if (!empty($input['group_id'])) {
        $groupId = (int)$input['group_id'];
    } elseif (!empty($input['id'])) {
        $groupId = (int)$input['id'];
    }
}

if ($groupId <= 0) {
    Response::error("Valid group_id is required.", "INVALID_GROUP_ID", 400);
}

$check = $pdo->prepare("SELECT id, group_name FROM student_groups WHERE id = :id");
$check->execute([':id' => $groupId]);
$group = $check->fetch();

if (!$group) {
    Response::error("Group not found.", "GROUP_NOT_FOUND", 404);
}

$pdo->prepare("DELETE FROM student_groups WHERE id = :id")->execute([':id' => $groupId]);

ActivityLogger::log($admin['id'], 'GROUP_DELETED', 'GROUP', $groupId, [
    'group_name' => $group['group_name']
]);

Response::success("Student group deleted successfully.", ['group_id' => $groupId]);
