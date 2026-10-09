<?php
/**
 * Admin Delete Class API
 * POST /api/admin/classes/delete.php
 * DELETE /api/admin/classes.php
 *
 * Safely deletes an academic class with:
 * - Compulsory Administrator Security PIN verification
 * - Explicit dependency checking (enrolled students, promotions, assignments)
 * - Zero cascade deletion of student records, attempts, or history
 * - Atomic database transaction
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../helpers/activity_logger.php';
require_once __DIR__ . '/../../../helpers/pin_verifier.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST' && $_SERVER['REQUEST_METHOD'] !== 'DELETE') {
    Response::error("Method not allowed. Use POST or DELETE.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$input = Response::getJsonInput();

$classId = isset($input['class_id']) ? (int)$input['class_id'] : (isset($_GET['class_id']) ? (int)$_GET['class_id'] : 0);
if ($classId <= 0) {
    Response::error("class_id is required.", "MISSING_CLASS_ID", 422);
}

$pdo = Database::getConnection();

// 1. Compulsory PIN verification for class deletion
PinVerifier::verifyAdminPin($pdo, (int)$admin['id'], $input['pin'] ?? null, 'DELETE_CLASS');

// 2. Fetch class record
$stmt = $pdo->prepare("SELECT id, class_name, academic_year FROM classes WHERE id = :id LIMIT 1");
$stmt->execute([':id' => $classId]);
$class = $stmt->fetch();

if (!$class) {
    Response::error("Class not found.", "CLASS_NOT_FOUND", 404);
}

// 3. Strict dependency checking
$enrolledStudents = 0;
$historicalPromotions = 0;
$testAssignments = 0;

try {
    $studentCountStmt = $pdo->prepare("SELECT COUNT(*) FROM users WHERE class_id = :id");
    $studentCountStmt->execute([':id' => $classId]);
    $enrolledStudents = (int)$studentCountStmt->fetchColumn();
} catch (Throwable $e) {
    error_log("Student count check error: " . $e->getMessage());
}

try {
    $promotionCountStmt = $pdo->prepare("SELECT COUNT(*) FROM class_upgrade_history WHERE old_class_id = :id1 OR new_class_id = :id2");
    $promotionCountStmt->execute([':id1' => $classId, ':id2' => $classId]);
    $historicalPromotions = (int)$promotionCountStmt->fetchColumn();
} catch (Throwable $e) {
    error_log("Promotion history check error: " . $e->getMessage());
}

try {
    $assignmentCountStmt = $pdo->prepare("
        SELECT COUNT(*) 
        FROM test_assignments ta 
        INNER JOIN users u ON u.id = ta.student_id 
        WHERE u.class_id = :id
    ");
    $assignmentCountStmt->execute([':id' => $classId]);
    $testAssignments = (int)$assignmentCountStmt->fetchColumn();
} catch (Throwable $e) {
    error_log("Assignment count check error: " . $e->getMessage());
}

$blockingReasons = [];
if ($enrolledStudents > 0) {
    $blockingReasons[] = "{$enrolledStudents} enrolled student(s)";
}
if ($historicalPromotions > 0) {
    $blockingReasons[] = "{$historicalPromotions} historical promotion audit record(s)";
}
if ($testAssignments > 0) {
    $blockingReasons[] = "{$testAssignments} active test assignment(s)";
}

if (!empty($blockingReasons)) {
    $detail = implode(", ", $blockingReasons);
    Response::error(
        "Cannot delete class '{$class['class_name']} ({$class['academic_year']})': {$detail} exist. Deleting this class would compromise data integrity. Please reassign or graduate students first.",
        "CLASS_HAS_DEPENDENCIES",
        409,
        [
            'enrolled_students'     => $enrolledStudents,
            'historical_promotions' => $historicalPromotions,
            'test_assignments'      => $testAssignments
        ]
    );
}

// 4. Safe transactional deletion
$pdo->beginTransaction();
try {
    $delStmt = $pdo->prepare("DELETE FROM classes WHERE id = :id");
    $delStmt->execute([':id' => $classId]);

    $pdo->commit();

    try {
        ActivityLogger::log($admin['id'], 'CLASS_DELETED', 'CLASS', $classId, [
            'class_name'    => $class['class_name'],
            'academic_year' => $class['academic_year']
        ]);
    } catch (Throwable $ignored) {}

    Response::success("Class '{$class['class_name']}' deleted successfully.", [
        'deleted_class_id' => $classId
    ]);
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Class deletion failed: " . $e->getMessage());
    Response::error("Failed to delete class: database constraint violation or active references exist.", "DATABASE_ERROR", 409);
}
