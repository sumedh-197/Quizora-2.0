<?php
/**
 * Session and Login History API
 * GET /api/auth/sessions.php - Retrieve current session, last login timestamp, and login history.
 * POST /api/auth/sessions.php - Revoke specific sessions or all other active sessions.
 *
 * Strict Security Policy:
 * - Strictly enforces authentication via AuthMiddleware.
 * - Never returns token hashes, passwords, or PINs.
 * - Operates only on sessions belonging to the authenticated user.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

$user = AuthMiddleware::authenticate();
$pdo = Database::getConnection();
$userId = (int)$user['id'];
$currentSessionId = (int)$user['session_id'];

if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    // 1. Fetch current session details
    $curStmt = $pdo->prepare("
        SELECT id, device_info, ip_address, is_active, created_at, last_activity_at
        FROM user_sessions
        WHERE id = :sid AND user_id = :uid
        LIMIT 1
    ");
    $curStmt->execute([':sid' => $currentSessionId, ':uid' => $userId]);
    $currentSession = $curStmt->fetch();

    if ($currentSession) {
        $currentSession['is_current'] = true;
        $currentSession['is_active'] = (bool)$currentSession['is_active'];
    }

    $rawLoc = (!empty($user['location']) && trim((string)$user['location']) !== '' && strtolower(trim((string)$user['location'])) !== 'null') 
        ? trim((string)$user['location']) 
        : null;
    // Discard untrusted/hardcoded labels like "HQ Operations"
    $userLocation = ($rawLoc !== null && strcasecmp($rawLoc, 'HQ Operations') !== 0) ? $rawLoc : null;

    // 2. Fetch last login session (most recent session before current one)
    $lastLoginStmt = $pdo->prepare("
        SELECT id, created_at, device_info, ip_address, is_active, revoked_at
        FROM user_sessions
        WHERE user_id = :uid AND id != :cur_sid
        ORDER BY id DESC
        LIMIT 1
    ");
    $lastLoginStmt->execute([':uid' => $userId, ':cur_sid' => $currentSessionId]);
    $prevSession = $lastLoginStmt->fetch();

    $lastLoginAt = $prevSession ? $prevSession['created_at'] : null;
    $lastLoginDevice = $prevSession ? ($prevSession['device_info'] ?: 'Recorded Device') : null;
    $lastLoginIp = $prevSession ? ($prevSession['ip_address'] ?: null) : null;
    $lastLoginStatus = null;
    if ($prevSession) {
        $lastLoginStatus = !empty($prevSession['revoked_at']) ? 'Logged Out' : ((bool)$prevSession['is_active'] ? 'Active' : 'Session Expired');
    }

    // 3. Fetch login history (up to 15 most recent sessions)
    $historyStmt = $pdo->prepare("
        SELECT id, device_info, ip_address, is_active, revoked_at, created_at, last_activity_at
        FROM user_sessions
        WHERE user_id = :uid
        ORDER BY id DESC
        LIMIT 15
    ");
    $historyStmt->execute([':uid' => $userId]);
    $rawHistory = $historyStmt->fetchAll();

    $history = [];
    foreach ($rawHistory as $row) {
        $history[] = [
            'id'               => (int)$row['id'],
            'device_info'      => $row['device_info'] ?: 'Android Device',
            'ip_address'       => $row['ip_address'] ?: 'Unknown IP',
            'is_active'        => (bool)$row['is_active'],
            'is_current'       => ((int)$row['id'] === $currentSessionId),
            'revoked_at'       => $row['revoked_at'],
            'created_at'       => $row['created_at'],
            'last_activity_at' => $row['last_activity_at'],
            'location'         => $userLocation
        ];
    }

    Response::success("Session details loaded successfully.", [
        'current_session' => $currentSession ? [
            'id'               => (int)$currentSession['id'],
            'device_info'      => $currentSession['device_info'] ?: 'Android Device',
            'ip_address'       => $currentSession['ip_address'] ?: 'Unknown IP',
            'is_active'        => (bool)$currentSession['is_active'],
            'is_current'       => true,
            'created_at'       => $currentSession['created_at'],
            'last_activity_at' => $currentSession['last_activity_at'],
            'location'         => $userLocation
        ] : null,
        'last_login_at'     => $lastLoginAt,
        'last_login_device' => $lastLoginDevice,
        'last_login_ip'     => $lastLoginIp,
        'last_login_status' => $lastLoginStatus,
        'location'          => $userLocation,
        'history'           => $history
    ]);
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $input = Response::getJsonInput();
    $action = $input['action'] ?? 'revoke_other_sessions';

    if ($action === 'revoke_other_sessions' || $action === 'revoke_all_others') {
        $stmt = $pdo->prepare("
            UPDATE user_sessions
            SET is_active = 0, revoked_at = NOW()
            WHERE user_id = :uid AND id != :cur_sid AND is_active = 1
        ");
        $stmt->execute([':uid' => $userId, ':cur_sid' => $currentSessionId]);
        $revokedCount = $stmt->rowCount();

        ActivityLogger::log($userId, 'SESSIONS_REVOKED_OTHERS', 'USER', $userId, [
            'count' => $revokedCount
        ]);

        Response::success("Revoked {$revokedCount} other active session(s).", [
            'revoked_count' => $revokedCount
        ]);
    } elseif ($action === 'revoke_session') {
        $targetSessionId = (int)($input['session_id'] ?? 0);
        if ($targetSessionId <= 0) {
            Response::error("Invalid session ID.", "INVALID_INPUT", 422);
        }

        $stmt = $pdo->prepare("
            UPDATE user_sessions
            SET is_active = 0, revoked_at = NOW()
            WHERE id = :sid AND user_id = :uid AND is_active = 1
        ");
        $stmt->execute([':sid' => $targetSessionId, ':uid' => $userId]);
        $revoked = $stmt->rowCount() > 0;

        ActivityLogger::log($userId, 'SESSION_REVOKED', 'USER', $userId, [
            'target_session_id' => $targetSessionId
        ]);

        Response::success("Session revoked successfully.", [
            'session_id' => $targetSessionId,
            'revoked'    => $revoked
        ]);
    } else {
        Response::error("Unsupported action. Use 'revoke_other_sessions' or 'revoke_session'.", "INVALID_ACTION", 400);
    }
}

Response::error("Method not allowed. Use GET or POST.", "METHOD_NOT_ALLOWED", 405);
