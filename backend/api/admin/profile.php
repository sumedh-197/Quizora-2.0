<?php
/**
 * Admin Profile API
 * GET  /api/admin/profile.php -> Fetch admin profile and security status
 * POST /api/admin/profile.php -> Update admin contact/profile fields
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

$admin = RoleMiddleware::requireAdmin();
$adminId = $admin['id'];
$pdo = Database::getConnection();

if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    $stmt = $pdo->prepare("
        SELECT id, role, first_name, middle_name, last_name, email,
               mobile_number, location, pin_hash, is_email_verified, status, created_at
        FROM users
        WHERE id = :id AND role = 'ADMIN'
    ");
    $stmt->execute([':id' => $adminId]);
    $user = $stmt->fetch();

    if (!$user) {
        Response::error("Admin user not found.", "NOT_FOUND", 404);
    }

    $profile = [
        'id'                => (int)$user['id'],
        'role'              => $user['role'],
        'first_name'        => $user['first_name'],
        'middle_name'       => $user['middle_name'],
        'last_name'         => $user['last_name'],
        'full_name'         => trim($user['first_name'] . ' ' . ($user['middle_name'] ? $user['middle_name'] . ' ' : '') . $user['last_name']),
        'email'             => $user['email'],
        'mobile_number'     => $user['mobile_number'],
        'location'          => $user['location'],
        'has_pin_configured'=> !empty($user['pin_hash']),
        'is_email_verified' => (int)$user['is_email_verified'] === 1,
        'status'            => $user['status'],
        'created_at'        => $user['created_at'],
        'app_info'          => [
            'app_name'    => 'Quizora',
            'version'     => '2.0.0',
            'environment' => 'Production',
            'description' => 'Online Examination & Assessment Platform'
        ]
    ];

    Response::success("Admin profile retrieved", ['profile' => $profile]);
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $input = Response::getJsonInput();

    $fields = [];
    $params = [':id' => $adminId];

    if (isset($input['first_name']) && trim((string)$input['first_name']) !== '') {
        $fields[] = "first_name = :fname";
        $params[':fname'] = trim((string)$input['first_name']);
    }
    if (array_key_exists('middle_name', $input)) {
        $fields[] = "middle_name = :mname";
        $params[':mname'] = $input['middle_name'] !== null ? trim((string)$input['middle_name']) : null;
    }
    if (isset($input['last_name']) && trim((string)$input['last_name']) !== '') {
        $fields[] = "last_name = :lname";
        $params[':lname'] = trim((string)$input['last_name']);
    }
    if (isset($input['mobile_number'])) {
        $mobile = Validator::validateMobile((string)$input['mobile_number']);
        $fields[] = "mobile_number = :mobile";
        $params[':mobile'] = $mobile;
    }
    if (isset($input['location']) && trim((string)$input['location']) !== '') {
        $fields[] = "location = :location";
        $params[':location'] = trim((string)$input['location']);
    }

    if (empty($fields)) {
        Response::error("No valid fields provided to update.", "NO_FIELDS", 422);
    }

    $sql = "UPDATE users SET " . implode(', ', $fields) . " WHERE id = :id";
    $pdo->prepare($sql)->execute($params);

    ActivityLogger::log($adminId, 'ADMIN_PROFILE_UPDATED', 'USER', $adminId);

    Response::success("Profile updated successfully.");
}

Response::error("Method not allowed. Use GET or POST.", "METHOD_NOT_ALLOWED", 405);
