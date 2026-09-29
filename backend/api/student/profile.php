<?php
/**
 * Student Profile API
 * GET  /api/student/profile.php -> Fetch profile
 * POST /api/student/profile.php -> Update location/mobile
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';

$student = RoleMiddleware::requireStudent();
$studentId = $student['id'];
$pdo = Database::getConnection();

if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    $stmt = $pdo->prepare("
        SELECT u.id, u.first_name, u.middle_name, u.last_name, u.email,
               u.mobile_number, u.location, u.created_at, c.class_name, c.academic_year, c.department
        FROM users u
        LEFT JOIN classes c ON c.id = u.class_id
        WHERE u.id = :id
    ");
    $stmt->execute([':id' => $studentId]);
    $profile = $stmt->fetch();

    Response::success("Profile retrieved", ['profile' => $profile]);
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    // CRITICAL SECURITY ENFORCEMENT:
    // Students can NEVER directly update their profile fields (mobile, location, etc.).
    // All updates create a profile change request requiring Administrator review and approval.
    Response::error(
        "Direct profile edits are not permitted. Please submit a Profile Change Request via /api/student/profile_request.php.",
        "DIRECT_EDIT_FORBIDDEN",
        403
    );
}

Response::error("Method not allowed. Use GET or POST.", "METHOD_NOT_ALLOWED", 405);
