<?php
/**
 * Verify Security PIN API
 * POST /api/auth/pin_verify.php
 *
 * Supports two modes:
 * 1. Unauthenticated PIN Login: Request contains { "email": "...", "pin": "..." }
 *    Verifies PIN and returns standard LoginResponseData (token + user object).
 * 2. Authenticated Sensitive Action Verification: Request contains { "pin": "..." } with Bearer token.
 *    Verifies that the authenticated user's PIN matches.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$input = Response::getJsonInput();
Validator::requireFields($input, ['pin']);
$pinCandidate = trim((string)$input['pin']);

$pdo = Database::getConnection();

if (!empty($input['email'])) {
    // Mode 1: PIN Login flow (Quick sign-in from LoginFragment)
    $email = Validator::validateEmail((string)$input['email']);

    $stmt = $pdo->prepare("
        SELECT u.*, c.class_name
        FROM users u
        LEFT JOIN classes c ON c.id = u.class_id
        WHERE u.email = :email
        LIMIT 1
    ");
    $stmt->execute([':email' => $email]);
    $user = $stmt->fetch();

    if (!$user) {
        Response::error("Invalid email address or PIN.", "INVALID_CREDENTIALS", 401);
    }

    $userId = (int)$user['id'];

    if ($user['status'] !== USER_ACTIVE) {
        Response::error("Your account has been deactivated. Please contact support.", "ACCOUNT_INACTIVE", 403);
    }

    if ((int)$user['is_email_verified'] !== 1) {
        Response::error("Please verify your email address before logging in.", "EMAIL_NOT_VERIFIED", 403, ['email' => $email]);
    }

    if ($user['approval_status'] === STATUS_PENDING) {
        Response::error("Your registration is pending administrator review. You will receive an email once approved.", "ACCOUNT_PENDING", 403);
    }

    if ($user['approval_status'] === STATUS_REJECTED) {
        $reason = $user['rejection_reason'] ?: "No specific reason provided.";
        Response::error("Your account registration was not approved: " . $reason, "ACCOUNT_REJECTED", 403);
    }

    if (empty($user['pin_hash'])) {
        Response::error("No security PIN has been set for this account. Please log in with password.", "PIN_NOT_SET", 400);
    }

    if (!password_verify($pinCandidate, $user['pin_hash'])) {
        ActivityLogger::log($userId, 'PIN_LOGIN_FAILED', 'USER', $userId);
        Response::error("Invalid security PIN. Please check and try again.", "INVALID_PIN", 401);
    }

    // 1. Generate cryptographically strong bearer token (64 hex characters)
    $rawToken = bin2hex(random_bytes(32));
    $tokenHash = hash('sha256', $rawToken);

    // 2. Prepare bounded client metadata (TiDB column length safe)
    $ip = substr(trim((string)($_SERVER['REMOTE_ADDR'] ?? '127.0.0.1')), 0, 45);
    $deviceInfo = isset($input['device_info'])
        ? substr(trim((string)$input['device_info']), 0, 255)
        : (method_exists('Validator', 'getDeviceFingerprint') ? Validator::getDeviceFingerprint() : substr(trim((string)($_SERVER['HTTP_USER_AGENT'] ?? 'Unknown Device')), 0, 255));

    // 3. Atomic single-device session transaction
    try {
        if (!$pdo->inTransaction()) {
            $pdo->beginTransaction();
        }

        // Insert new active session first
        $sessionInsert = $pdo->prepare("
            INSERT INTO user_sessions (
                user_id, session_token_hash, device_info, ip_address, is_active, last_activity_at, created_at
            ) VALUES (
                :user_id, :token_hash, :device_info, :ip, 1, NOW(), NOW()
            )
        ");
        $sessionInsert->execute([
            ':user_id'     => $userId,
            ':token_hash'  => $tokenHash,
            ':device_info' => $deviceInfo,
            ':ip'          => $ip
        ]);

        // Revoke all prior active sessions for this user (excluding the newly created session)
        $revokeStmt = $pdo->prepare("
            UPDATE user_sessions
            SET is_active = 0, revoked_at = NOW()
            WHERE user_id = :user_id AND is_active = 1 AND session_token_hash != :token_hash
        ");
        $revokeStmt->execute([
            ':user_id'    => $userId,
            ':token_hash' => $tokenHash
        ]);

        $pdo->commit();
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) {
            $pdo->rollBack();
        }
        $sqlState = ($e instanceof PDOException) ? ($e->getCode() ?: 'UNKNOWN') : 'NON_PDO';
        $errClass = get_class($e);
        error_log("PIN session creation failure [Class: {$errClass}, SQLSTATE: {$sqlState}]: " . $e->getMessage());
        Response::error("An error occurred during authentication.", "AUTH_ERROR", 500);
    }

    // 4. Non-critical audit logging
    try {
        ActivityLogger::log($userId, 'PIN_LOGIN_SUCCESS', 'USER', $userId);
    } catch (Throwable $logEx) {
        error_log("Non-critical activity log failure: " . $logEx->getMessage());
    }

        Response::success("PIN login successful.", [
            'token'    => $rawToken,
            'verified' => true,
            'user'     => [
                'id'            => $userId,
                'role'          => $user['role'],
                'first_name'    => $user['first_name'],
                'middle_name'   => $user['middle_name'],
                'last_name'     => $user['last_name'],
                'email'         => $user['email'],
                'mobile_number' => $user['mobile_number'],
                'location'      => $user['location'],
                'class_id'      => $user['class_id'] ? (int)$user['class_id'] : null,
                'class_name'    => $user['class_name'] ?? 'Not Assigned',
                'has_pin'       => true
            ]
        ]);
} else {
    // Mode 2: Authenticated PIN verification for sensitive in-app operations
    $currentUser = AuthMiddleware::authenticate();
    $userId = (int)$currentUser['id'];

    $stmt = $pdo->prepare("SELECT pin_hash FROM users WHERE id = :id LIMIT 1");
    $stmt->execute([':id' => $userId]);
    $userRow = $stmt->fetch();

    if (!$userRow || empty($userRow['pin_hash'])) {
        Response::error("No security PIN has been set for this account. Please set a PIN in account settings.", "PIN_NOT_SET", 400);
    }

    if (!password_verify($pinCandidate, $userRow['pin_hash'])) {
        ActivityLogger::log($userId, 'PIN_VERIFICATION_FAILED', 'USER', $userId);
        Response::error("Invalid security PIN. Please check and try again.", "INVALID_PIN", 403);
    }

    ActivityLogger::log($userId, 'PIN_VERIFIED', 'USER', $userId);

    Response::success("PIN successfully verified.", [
        'verified' => true
    ]);
}
