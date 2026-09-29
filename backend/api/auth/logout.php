<?php
/**
 * Logout API
 * POST /api/auth/logout.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$user = AuthMiddleware::authenticate();

$pdo = Database::getConnection();
$stmt = $pdo->prepare("
    UPDATE user_sessions
    SET is_active = 0, revoked_at = NOW()
    WHERE id = :session_id
");
$stmt->execute([':session_id' => $user['session_id']]);

ActivityLogger::log($user['id'], 'USER_LOGOUT', 'USER', $user['id']);

Response::success("Logged out successfully.");
