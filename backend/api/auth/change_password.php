<?php
/**
 * Change Password API (Authenticated)
 * POST /api/auth/change_password.php
 *
 * Allows authenticated students or admins to change password by verifying current password.
 * Enforces strong password rules and revokes other active sessions.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$currentUser = AuthMiddleware::authenticate();
$userId = (int)$currentUser['id'];

$input = Response::getJsonInput();

$currentPassword = (string)($input['current_password'] ?? $input['old_password'] ?? '');
$newPassword = (string)($input['new_password'] ?? '');
$confirmPassword = (string)($input['confirm_password'] ?? $newPassword);

if (empty($currentPassword) || empty($newPassword)) {
    Response::error("Current password and new password are required.", "MISSING_REQUIRED_FIELDS", 422);
}

Validator::validatePassword($newPassword);

if ($newPassword !== $confirmPassword) {
    Response::error("New passwords do not match.", "PASSWORD_MISMATCH", 422);
}

$pdo = Database::getConnection();

// Check recent failed password attempts to prevent brute-force on current_password
$failCheckStmt = $pdo->prepare("
    SELECT COUNT(*) 
    FROM activity_logs 
    WHERE user_id = :uid AND action = 'PASSWORD_CHANGE_FAILED' 
      AND created_at >= DATE_SUB(NOW(), INTERVAL 15 MINUTE)
");
$failCheckStmt->execute([':uid' => $userId]);
$failedAttempts = (int)$failCheckStmt->fetchColumn();

if ($failedAttempts >= 5) {
    Response::error("Too many failed password change attempts. Please try again after 15 minutes.", "RATE_LIMITED", 429);
}

// Fetch current password hash
$stmt = $pdo->prepare("SELECT password_hash FROM users WHERE id = :id LIMIT 1");
$stmt->execute([':id' => $userId]);
$userRow = $stmt->fetch();

if (!$userRow || !password_verify($currentPassword, $userRow['password_hash'])) {
    ActivityLogger::log($userId, 'PASSWORD_CHANGE_FAILED', 'USER', $userId);
    Response::error("Current password is incorrect.", "INVALID_CURRENT_PASSWORD", 401);
}

if (password_verify($newPassword, $userRow['password_hash'])) {
    Response::error("New password cannot be identical to current password.", "PASSWORD_REUSED", 422);
}

// Generate new hash
$newHash = password_hash($newPassword, PASSWORD_BCRYPT, ['cost' => 12]);
if ($newHash === false) {
    Response::error("Failed to secure new password.", "HASH_ERROR", 500);
}

$pdo->beginTransaction();
try {
    // Update password hash
    $updateStmt = $pdo->prepare("UPDATE users SET password_hash = :hash, updated_at = NOW() WHERE id = :id");
    $updateStmt->execute([
        ':hash' => $newHash,
        ':id'   => $userId
    ]);

    // Single-device policy: Revoke all OTHER sessions except the current one
    $revokeStmt = $pdo->prepare("
        UPDATE user_sessions
        SET is_active = 0, revoked_at = NOW()
        WHERE user_id = :user_id AND id != :current_session_id AND is_active = 1
    ");
    $revokeStmt->execute([
        ':user_id'            => $userId,
        ':current_session_id' => (int)$currentUser['session_id']
    ]);

    $pdo->commit();

    ActivityLogger::log($userId, 'PASSWORD_CHANGED', 'USER', $userId);

    Response::success("Password successfully changed.");
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Change password failed: " . $e->getMessage());
    Response::error("An error occurred while changing password.", "SERVER_ERROR", 500);
}
