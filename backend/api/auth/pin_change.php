<?php
/**
 * Change Security PIN API (Authenticated)
 * POST /api/auth/pin_change.php
 *
 * Changes the user's security PIN by validating the current PIN.
 * Securely hashes the new PIN with BCrypt.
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

$currentPin = trim((string)($input['current_pin'] ?? $input['old_pin'] ?? ''));
$newPin = trim((string)($input['new_pin'] ?? ''));
$confirmPin = trim((string)($input['confirm_pin'] ?? $newPin));

if (empty($currentPin) || empty($newPin)) {
    Response::error("Current PIN and new PIN are required.", "MISSING_REQUIRED_FIELDS", 422);
}

if (!preg_match('/^\d{4,6}$/', $newPin)) {
    Response::error("New security PIN must be 4 to 6 numeric digits.", "INVALID_PIN_FORMAT", 422);
}

if ($newPin !== $confirmPin) {
    Response::error("PINs do not match.", "PIN_MISMATCH", 422);
}

$pdo = Database::getConnection();

// Verify current PIN
$stmt = $pdo->prepare("SELECT pin_hash FROM users WHERE id = :id LIMIT 1");
$stmt->execute([':id' => $userId]);
$userRow = $stmt->fetch();

if (!$userRow || empty($userRow['pin_hash'])) {
    Response::error("No security PIN has been set for this account. Please set a PIN first.", "PIN_NOT_SET", 400);
}

if (!password_verify($currentPin, $userRow['pin_hash'])) {
    Response::error("Current security PIN is incorrect.", "INVALID_CURRENT_PIN", 401);
}

if (password_verify($newPin, $userRow['pin_hash'])) {
    Response::error("New security PIN cannot be identical to current PIN.", "PIN_REUSED", 422);
}

$newPinHash = password_hash($newPin, PASSWORD_BCRYPT, ['cost' => 12]);
if ($newPinHash === false) {
    Response::error("Failed to secure new PIN.", "HASH_ERROR", 500);
}

$updateStmt = $pdo->prepare("UPDATE users SET pin_hash = :pin_hash, updated_at = NOW() WHERE id = :id");
$updateStmt->execute([
    ':pin_hash' => $newPinHash,
    ':id'       => $userId
]);

ActivityLogger::log($userId, 'PIN_CHANGED', 'USER', $userId);

Response::success("Security PIN successfully updated.");
