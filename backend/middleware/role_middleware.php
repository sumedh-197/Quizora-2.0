<?php
/**
 * Role-Based Authorization Middleware
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/auth_middleware.php';

class RoleMiddleware {
    public static function requireAdmin(): array {
        $user = AuthMiddleware::authenticate();

        if ($user['role'] !== ROLE_ADMIN) {
            Response::error("Access denied. Administrator privileges required.", "FORBIDDEN", 403);
        }

        return $user;
    }

    public static function requireStudent(): array {
        $user = AuthMiddleware::authenticate();

        if ($user['role'] !== ROLE_STUDENT) {
            Response::error("Access denied. Student portal only.", "FORBIDDEN", 403);
        }

        if ($user['is_email_verified'] !== 1) {
            Response::error("Email verification is pending.", "EMAIL_UNVERIFIED", 403);
        }

        if ($user['approval_status'] !== STATUS_APPROVED) {
            Response::error("Your registration is pending administrator approval.", "ACCOUNT_PENDING", 403);
        }

        return $user;
    }
}
