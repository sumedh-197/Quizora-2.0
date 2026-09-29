<?php
/**
 * Set Security PIN API (Authenticated)
 * POST /api/auth/pin_set.php
 *
 * Sets a 4-6 digit security PIN for an account that does not currently have one set.
 * Hash is stored in users.pin_hash with BCrypt cost 12. Plaintext PIN is NEVER stored.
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
Validator::requireFields($input, ['pin']);

$pin = trim((string)$input['pin']);
$confirmPin = isset($input['confirm_pin']) ? trim((string)$input['confirm_pin']) : $pin;

// Validate format: 4 to 6 digits
if (!preg_match('/^\d{4,6}$/', $pin)) {
    Response::error("Security PIN must be 4 to 6 numeric digits.", "INVALID_PIN_FORMAT", 422);
}

if ($pin !== $confirmPin) {
    Response::error("PINs do not match.", "PIN_MISMATCH", 422);
}

$pdo = Database::getConnection();

// Check if PIN is already set
$stmt = $pdo->prepare("SELECT pin_hash FROM users WHERE id = :id LIMIT 1");
$stmt->execute([':id' => $userId]);
$userRow = $stmt->fetch();

if ($userRow && !empty($userRow['pin_hash'])) {
    Response::error("A security PIN is already configured for this account. Use the change or reset PIN flow.", "PIN_ALREADY_SET", 409);
}

// Generate BCrypt hash
$pinHash = password_hash($pin, PASSWORD_BCRYPT, ['cost' => 12]);
if ($pinHash === false) {
    Response::error("Failed to secure security PIN.", "HASH_ERROR", 500);
}

$updateStmt = $pdo->prepare("UPDATE users SET pin_hash = :pin_hash, updated_at = NOW() WHERE id = :id");
$updateStmt->execute([
    ':pin_hash' => $pinHash,
    ':id'       => $userId
]);

ActivityLogger::log($userId, 'PIN_CONFIGURED', 'USER', $userId);

Response::success("Security PIN successfully set.", [
    'has_pin' => true
]);
