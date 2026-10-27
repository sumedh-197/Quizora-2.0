<?php
/**
 * Authentication Middleware
 * Quizora 2.0 Backend
 *
 * Extracts and verifies Bearer token against active user_sessions.
 * Single-device session rule: If user logged in from another device,
 * previous session is revoked (is_active = 0) and fails with 401.
 */

declare(strict_types=1);

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../helpers/response.php';

class AuthMiddleware {
    /**
     * Alias for authenticate()
     */
    public static function requireAuth(): array {
        return self::authenticate();
    }

    public static function authenticate(): array {
        $authHeader = '';
        if (!empty($_SERVER['HTTP_AUTHORIZATION'])) {
            $authHeader = trim($_SERVER['HTTP_AUTHORIZATION']);
        } elseif (!empty($_SERVER['REDIRECT_HTTP_AUTHORIZATION'])) {
            $authHeader = trim($_SERVER['REDIRECT_HTTP_AUTHORIZATION']);
        } elseif (function_exists('getallheaders')) {
            $headers = getallheaders();
            $authHeader = $headers['Authorization'] ?? $headers['authorization'] ?? '';
        }

        // Support token in query string for media/attachment streaming (e.g. <img> tags)
        if (empty($authHeader) && !empty($_GET['token'])) {
            $authHeader = 'Bearer ' . trim((string)$_GET['token']);
        }

        if (empty($authHeader) || !preg_match('/Bearer\s+(\S+)/i', $authHeader, $matches)) {
            Response::error("Authorization token required. Pass header 'Authorization: Bearer <token>'", "UNAUTHORIZED", 401);
        }

        $rawToken = $matches[1];
        $tokenHash = hash('sha256', $rawToken);

        $pdo = Database::getConnection();

        // Query session joining user and class
        $stmt = $pdo->prepare("
            SELECT s.id as session_id, s.user_id, s.is_active, s.created_at as session_created_at,
                   u.id, u.role, u.first_name, u.middle_name, u.last_name, u.email,
                   u.mobile_number, u.location, u.class_id, u.is_email_verified,
                   u.approval_status, u.rejection_reason, u.status, u.pin_hash,
                   c.class_name
            FROM user_sessions s
            JOIN users u ON u.id = s.user_id
            LEFT JOIN classes c ON c.id = u.class_id
            WHERE s.session_token_hash = :token_hash
            LIMIT 1
        ");
        $stmt->execute([':token_hash' => $tokenHash]);
        $row = $stmt->fetch();

        if (!$row || (int)$row['is_active'] !== 1) {
            Response::error("Session is invalid, expired, or was logged out by another device.", "SESSION_REVOKED", 401);
        }

        // Check session age against configured lifetime
        $sessionCreatedAt = strtotime($row['session_created_at']);
        if ($sessionCreatedAt !== false && ($sessionCreatedAt + (SESSION_LIFETIME_HOURS * 3600)) < time()) {
            $pdo->prepare("UPDATE user_sessions SET is_active = 0, revoked_at = NOW() WHERE id = :sid")
                ->execute([':sid' => $row['session_id']]);
            Response::error("Session has expired. Please log in again.", "SESSION_EXPIRED", 401);
        }

        if ($row['status'] !== USER_ACTIVE) {
            Response::error("Your account has been deactivated. Please contact the administrator.", "ACCOUNT_INACTIVE", 403);
        }

        // Update last activity timestamp
        $updateStmt = $pdo->prepare("UPDATE user_sessions SET last_activity_at = NOW() WHERE id = :sid");
        $updateStmt->execute([':sid' => $row['session_id']]);

        return [
            'id'                => (int)$row['id'],
            'session_id'        => (int)$row['session_id'],
            'role'              => $row['role'],
            'first_name'        => $row['first_name'],
            'middle_name'       => $row['middle_name'],
            'last_name'         => $row['last_name'],
            'email'             => $row['email'],
            'mobile_number'     => $row['mobile_number'],
            'location'          => $row['location'],
            'class_id'          => $row['class_id'] ? (int)$row['class_id'] : null,
            'class_name'        => $row['class_name'] ?? null,
            'is_email_verified' => (int)$row['is_email_verified'],
            'approval_status'   => $row['approval_status'],
            'status'            => $row['status'],
            'has_pin'           => !empty($row['pin_hash'])
        ];
    }
}
