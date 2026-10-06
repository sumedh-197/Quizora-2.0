<?php
/**
 * Admin Student Promotion / Upgrade API
 * POST /api/admin/students/promote.php
 *
 * Promotes students from their current class or source class to a target destination class.
 * Supports:
 * 1. Promoting specific selected student IDs (with or without source class).
 * 2. Promoting all active approved students in a source class if student_ids is omitted or empty.
 *
 * Ensures:
 * - Atomic transaction
 * - Updates users.class_id
 * - Preserves ALL historical attempts, answers, and test scores
 * - Records audit trail in class_upgrade_history (per student)
 * - Creates system notifications for each promoted student
 * - Never creates duplicate user accounts
 * - Idempotent protection against duplicate promotions
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../helpers/activity_logger.php';
require_once __DIR__ . '/../../../helpers/pin_verifier.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$input = Response::getJsonInput();

$sourceClassId = isset($input['source_class_id']) ? (int)$input['source_class_id'] : (isset($input['from_class_id']) ? (int)$input['from_class_id'] : 0);
$targetClassId = isset($input['target_class_id']) ? (int)$input['target_class_id'] : (isset($input['to_class_id']) ? (int)$input['to_class_id'] : 0);
$targetClassName = isset($input['target_class_name']) ? trim((string)$input['target_class_name']) : (isset($input['destination_class_name']) ? trim((string)$input['destination_class_name']) : '');
$studentIds = isset($input['student_ids']) && is_array($input['student_ids']) ? $input['student_ids'] : [];
$remarks = isset($input['remarks']) ? trim((string)$input['remarks']) : (isset($input['academic_year_note']) ? trim((string)$input['academic_year_note']) : (isset($input['note']) ? trim((string)$input['note']) : null));

$pdo = Database::getConnection();

// Compulsory PIN verification for class promotion
PinVerifier::verifyAdminPin($pdo, (int)$admin['id'], $input['pin'] ?? null, 'CLASS_PROMOTION');

function advanceAcademicYear(string $year): string {
    $year = trim($year);
    // Format YYYY-YY (e.g. 2025-26 -> 2026-27)
    if (preg_match('/^(\d{4})-(\d{2})$/', $year, $m)) {
        $start = (int)$m[1] + 1;
        $end = ((int)$m[2] + 1) % 100;
        return sprintf("%04d-%02d", $start, $end);
    }
    // Format YYYY-YYYY (e.g. 2025-2026 -> 2026-2027)
    if (preg_match('/^(\d{4})-(\d{4})$/', $year, $m)) {
        $start = (int)$m[1] + 1;
        $end = (int)$m[2] + 1;
        return sprintf("%04d-%04d", $start, $end);
    }
    // Format YYYY (e.g. 2025 -> 2026)
    if (preg_match('/^(\d{4})$/', $year, $m)) {
        return (string)((int)$m[1] + 1);
    }
    $cur = (int)date('Y');
    return sprintf("%04d-%02d", $cur, ($cur + 1) % 100);
}

// Fetch source class if specified
$sourceClass = null;
if ($sourceClassId > 0) {
    $srcStmt = $pdo->prepare("SELECT id, class_name, academic_year, department FROM classes WHERE id = :id");
    $srcStmt->execute([':id' => $sourceClassId]);
    $sourceClass = $srcStmt->fetch();
}

// If destination class name is given instead of ID, resolve or auto-create destination class
if ($targetClassId <= 0 && !empty($targetClassName)) {
    $computedYear = ($sourceClass && !empty($sourceClass['academic_year']))
        ? advanceAcademicYear((string)$sourceClass['academic_year'])
        : advanceAcademicYear(date('Y') . '-' . substr((string)(date('Y') + 1), -2));

    // Check if target class already exists with targetClassName and computedYear
    $checkTgt = $pdo->prepare("SELECT id, class_name, academic_year, is_active FROM classes WHERE class_name = :cname AND academic_year = :year LIMIT 1");
    $checkTgt->execute([':cname' => $targetClassName, ':year' => $computedYear]);
    $existingTgt = $checkTgt->fetch();

    if ($existingTgt) {
        $targetClassId = (int)$existingTgt['id'];
        $targetClass = $existingTgt;
    } else {
        // Auto-create destination class with advanced academic year
        $createTgt = $pdo->prepare("
            INSERT INTO classes (class_name, academic_year, department, is_active)
            VALUES (:cname, :year, :dept, 1)
        ");
        $createTgt->execute([
            ':cname' => $targetClassName,
            ':year'  => $computedYear,
            ':dept'  => $sourceClass['department'] ?? null
        ]);
        $targetClassId = (int)$pdo->lastInsertId();
        $targetClass = [
            'id'            => $targetClassId,
            'class_name'    => $targetClassName,
            'academic_year' => $computedYear,
            'is_active'     => 1
        ];
    }
}

if ($targetClassId <= 0) {
    Response::error("Target destination class is required.", "MISSING_TARGET_CLASS", 422);
}

if ($sourceClassId > 0 && $sourceClassId === $targetClassId) {
    Response::error("Source and destination class cannot be identical.", "IDENTICAL_CLASSES", 422);
}

// Validate target class exists and is active
if (!isset($targetClass) || empty($targetClass)) {
    $classStmt = $pdo->prepare("SELECT id, class_name, academic_year, is_active FROM classes WHERE id = :id");
    $classStmt->execute([':id' => $targetClassId]);
    $targetClass = $classStmt->fetch();
}

if (!$targetClass) {
    Response::error("Target class not found.", "CLASS_NOT_FOUND", 404);
}

if ((int)$targetClass['is_active'] !== 1) {
    Response::error("Target class is currently inactive.", "CLASS_INACTIVE", 400);
}

// Determine student IDs to promote
$sanitizedStudentIds = [];
if (!empty($studentIds)) {
    $sanitizedStudentIds = array_unique(array_filter(array_map('intval', $studentIds), fn($id) => $id > 0));
} elseif ($sourceClassId > 0) {
    // Promote all active approved students from source class
    $fetchSourceStmt = $pdo->prepare("
        SELECT id FROM users
        WHERE class_id = :src_id
          AND role = 'STUDENT'
          AND approval_status = 'APPROVED'
          AND status = 'ACTIVE'
    ");
    $fetchSourceStmt->execute([':src_id' => $sourceClassId]);
    $sanitizedStudentIds = $fetchSourceStmt->fetchAll(PDO::FETCH_COLUMN);
    $sanitizedStudentIds = array_map('intval', $sanitizedStudentIds);
} else {
    Response::error("Please provide either student_ids or source_class_id.", "MISSING_TARGETS", 422);
}

if (empty($sanitizedStudentIds)) {
    Response::error("No active approved students found to promote.", "NO_ELIGIBLE_STUDENTS", 422);
}

$pdo->beginTransaction();

try {
    // Fetch students to promote with row locking to prevent race conditions
    $inPlaceholders = implode(',', array_fill(0, count($sanitizedStudentIds), '?'));
    $fetchSql = "
        SELECT u.id, u.first_name, u.last_name, u.email, u.class_id,
               c.class_name as current_class_name, c.academic_year as current_academic_year
        FROM users u
        LEFT JOIN classes c ON c.id = u.class_id
        WHERE u.id IN ({$inPlaceholders}) AND u.role = 'STUDENT'
        FOR UPDATE
    ";
    $fetchStmt = $pdo->prepare($fetchSql);
    $fetchStmt->execute(array_values($sanitizedStudentIds));
    $allStudents = $fetchStmt->fetchAll();

    // Filter out students who are already in target class to prevent redundant promotion
    $studentsToPromote = array_filter($allStudents, function ($st) use ($targetClassId) {
        return (int)($st['class_id'] ?? 0) !== $targetClassId;
    });

    if (empty($studentsToPromote)) {
        throw new RuntimeException("All selected students are already enrolled in {$targetClass['class_name']}.");
    }

    $updateUserStmt = $pdo->prepare("UPDATE users SET class_id = :target_class_id WHERE id = :student_id");
    
    $historyStmt = $pdo->prepare("
        INSERT INTO class_upgrade_history 
        (student_id, old_class_id, old_academic_year, new_class_id, new_academic_year, promoted_by_admin_id, remarks)
        VALUES (:student_id, :old_class_id, :old_year, :new_class_id, :new_year, :admin_id, :remarks)
    ");

    $createNotifStmt = $pdo->prepare("
        INSERT INTO notifications (title, message, category, target_role, created_by_admin_id)
        VALUES (:title, :msg, 'ACCOUNT', 'STUDENT', :admin_id)
    ");

    $deliverNotifStmt = $pdo->prepare("
        INSERT INTO user_notifications (user_id, notification_id, is_read)
        VALUES (:uid, :nid, 0)
    ");

    $promotedCount = 0;

    foreach ($studentsToPromote as $st) {
        $studentId = (int)$st['id'];
        $oldClassId = $st['class_id'] ? (int)$st['class_id'] : null;
        $oldAcademicYear = $st['current_academic_year'] ?? 'N/A';

        // Update student class pointer
        $updateUserStmt->execute([
            ':target_class_id' => $targetClassId,
            ':student_id'      => $studentId
        ]);

        // Insert into promotion audit history
        $historyStmt->execute([
            ':student_id'   => $studentId,
            ':old_class_id' => $oldClassId,
            ':old_year'     => $oldAcademicYear,
            ':new_class_id' => $targetClassId,
            ':new_year'     => $targetClass['academic_year'],
            ':admin_id'     => $admin['id'],
            ':remarks'      => $remarks
        ]);

        // Notify student about promotion
        $notifTitle = "Academic Promotion Notification";
        $notifMsg = sprintf(
            "Congratulations! You have been promoted to %s (%s). All your past test attempts and academic history remain intact.",
            $targetClass['class_name'],
            $targetClass['academic_year']
        );

        $createNotifStmt->execute([
            ':title'    => $notifTitle,
            ':msg'      => $notifMsg,
            ':admin_id' => $admin['id']
        ]);
        $notifId = (int)$pdo->lastInsertId();

        $deliverNotifStmt->execute([
            ':uid' => $studentId,
            ':nid' => $notifId
        ]);

        $promotedCount++;
    }

    $pdo->commit();

    ActivityLogger::log($admin['id'], 'STUDENTS_PROMOTED', 'CLASS', $targetClassId, [
        'promoted_count'    => $promotedCount,
        'target_class_name' => $targetClass['class_name'],
        'academic_year'     => $targetClass['academic_year'],
        'student_ids'       => array_column($studentsToPromote, 'id')
    ]);

    Response::success("Successfully promoted {$promotedCount} student(s) to {$targetClass['class_name']} ({$targetClass['academic_year']}).", [
        'promoted_count'       => $promotedCount,
        'target_class_id'      => $targetClassId,
        'target_class_name'    => $targetClass['class_name'],
        'target_academic_year' => $targetClass['academic_year']
    ]);
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Student promotion error: " . $e->getMessage());
    Response::error("Failed to promote students: " . $e->getMessage(), "PROMOTION_FAILED", 500);
}
