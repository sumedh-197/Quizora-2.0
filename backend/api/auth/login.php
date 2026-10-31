<?php
/**
 * User Login API (Student & Admin)
 * POST /api/auth/login.php
 *
 * Implements strict single-device session invalidation.
 * Revokes prior active sessions and generates fresh token hash.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$input = Response::getJsonInput();
Validator::requireFields($input, ['email', 'password']);

$email = Validator::validateEmail((string)$input['email']);
$password = (string)$input['password'];
$deviceInfo = isset($input['device_info']) ? substr(trim((string)$input['device_info']), 0, 255) : null;

$pdo = Database::getConnection();

$stmt = $pdo->prepare("
    SELECT u.id, u.role, u.first_name, u.middle_name, u.last_name, u.email,
           u.mobile_number, u.location, u.class_id, u.password_hash, u.pin_hash,
           u.is_email_verified, u.approval_status, u.rejection_reason, u.status,
           c.class_name
    FROM users u
    LEFT JOIN classes c ON c.id = u.class_id
    WHERE u.email = :email
    LIMIT 1
");
$stmt->execute([':email' => $email]);
$user = $stmt->fetch();

if (!$user || !password_verify($password, $user['password_hash'])) {
    Response::error("Invalid email address or password.", "INVALID_CREDENTIALS", 401);
}

$userId = (int)$user['id'];

// Check account status
if ($user['status'] !== USER_ACTIVE) {
    Response::error("Your account has been deactivated. Please contact support.", "ACCOUNT_INACTIVE", 403);
}

// Student specific checks
if ($user['role'] === ROLE_STUDENT) {
    if ((int)$user['is_email_verified'] !== 1) {
        Response::error(
            "Please verify your email address with the OTP before logging in.",
            "EMAIL_NOT_VERIFIED",
            403,
            ['user_id' => $userId, 'email' => $user['email'], 'requires_otp' => true]
        );
    }

    if ($user['approval_status'] === STATUS_PENDING) {
        Response::error(
            "Your registration request has been submitted and is awaiting administrator approval.",
            "ACCOUNT_PENDING",
            403,
            ['user_id' => $userId, 'approval_status' => STATUS_PENDING]
        );
    }

    if ($user['approval_status'] === STATUS_REJECTED) {
        $reason = $user['rejection_reason'] ?: "No specific reason provided.";
        Response::error(
            "Your account registration was not approved: " . $reason,
            "ACCOUNT_REJECTED",
            403,
            ['user_id' => $userId, 'approval_status' => STATUS_REJECTED, 'reason' => $reason]
        );
    }
}

// Admin specific checks
if ($user['role'] === ROLE_ADMIN) {
    if ($user['approval_status'] !== STATUS_APPROVED) {
        Response::error("Administrative account is not authorized.", "ADMIN_UNAUTHORIZED", 403);
    }
}

// -------------------------------------------------------------
// SINGLE-DEVICE SESSION ENFORCEMENT
// -------------------------------------------------------------
try {
    if (!$pdo->inTransaction()) {
        $pdo->beginTransaction();
    }

    // 1. Revoke all previous active sessions for this user
    $revokeStmt = $pdo->prepare("
        UPDATE user_sessions
        SET is_active = 0, revoked_at = NOW()
        WHERE user_id = :user_id AND is_active = 1
    ");
    $revokeStmt->execute([':user_id' => $userId]);

    // 2. Generate cryptographically strong bearer token (64 hex characters)
    $rawToken = bin2hex(random_bytes(32));
    $tokenHash = hash('sha256', $rawToken);

    // 3. Store only token hash in user_sessions with explicit timestamps
    $ip = substr(trim((string)($_SERVER['REMOTE_ADDR'] ?? '127.0.0.1')), 0, 45);
    $finalDeviceInfo = $deviceInfo ?: Validator::getDeviceFingerprint();

    $sessionInsert = $pdo->prepare("
        INSERT INTO user_sessions (user_id, session_token_hash, device_info, ip_address, is_active, last_activity_at, created_at)
        VALUES (:user_id, :token_hash, :device_info, :ip, 1, NOW(), NOW())
    ");
    $sessionInsert->execute([
        ':user_id'     => $userId,
        ':token_hash'  => $tokenHash,
        ':device_info' => $finalDeviceInfo,
        ':ip'          => $ip
    ]);

    $pdo->commit();

    ActivityLogger::log($userId, 'USER_LOGIN', 'USER', $userId, [
        'device' => $finalDeviceInfo,
        'role'   => $user['role']
    ]);

    Response::success("Login successful", [
        'token' => $rawToken,
        'user'  => [
            'id'            => $userId,
            'role'          => $user['role'],
            'first_name'    => $user['first_name'],
            'middle_name'   => $user['middle_name'],
            'last_name'     => $user['last_name'],
            'email'         => $user['email'],
            'mobile_number' => $user['mobile_number'],
            'location'      => $user['location'],
            'class_id'      => $user['class_id'] ? (int)$user['class_id'] : null,
            'class_name'    => $user['class_name'],
            'has_pin'       => !empty($user['pin_hash'])
        ]
    ]);
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    $sqlState = ($e instanceof PDOException) ? ($e->getCode() ?: 'UNKNOWN') : 'NON_PDO';
    $errClass = get_class($e);
    $driverInfo = ($e instanceof PDOException && !empty($e->errorInfo)) ? json_encode($e->errorInfo) : '';
    error_log("Login session creation failure [Class: {$errClass}, SQLSTATE: {$sqlState}, DriverInfo: {$driverInfo}]: " . $e->getMessage());
    Response::error("Failed to establish authentication session.", "LOGIN_FAILED", 500);
}
