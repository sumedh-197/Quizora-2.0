<?php
/**
 * Verify Session API
 * GET /api/auth/verify_session.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET' && $_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use GET or POST.", "METHOD_NOT_ALLOWED", 405);
}

$user = AuthMiddleware::authenticate();

// Fetch class name if student
$className = null;
if ($user['class_id']) {
    $pdo = Database::getConnection();
    $cStmt = $pdo->prepare("SELECT class_name FROM classes WHERE id = :id");
    $cStmt->execute([':id' => $user['class_id']]);
    $className = $cStmt->fetchColumn() ?: null;
}

$user['class_name'] = $className;

Response::success("Session is valid", ['user' => $user]);
