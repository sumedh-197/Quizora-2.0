<?php
/**
 * Quizora Security PIN Verification Helper
 * backend/helpers/pin_verifier.php
 *
 * Verifies Administrator Security PIN with:
 * - BCrypt verification against users.pin_hash
 * - Account-level rate limiting and temporary lockout
 * - Protection against timing attacks
 * - Activity logging
 */

declare(strict_types=1);

require_once __DIR__ . '/response.php';
require_once __DIR__ . '/activity_logger.php';

class PinVerifier
{
    private const MAX_FAILED_ATTEMPTS = 5;
    private const LOCKOUT_MINUTES = 15;

    /**
     * Verifies the administrator's security PIN for sensitive operations.
     *
     * @param PDO $pdo Shared database connection
     * @param int $adminId ID of the authenticated administrator
     * @param string|null $pin Candidate PIN submitted in request
     * @param string $actionName Action descriptor for audit logging (e.g. 'DEACTIVATE_STUDENT', 'PUBLISH_TEST')
     * @return bool True if valid, otherwise outputs JSON error and exits
     */
    public static function verifyAdminPin(PDO $pdo, int $adminId, ?string $pin, string $actionName = 'SENSITIVE_ACTION'): bool
    {
        if ($adminId <= 0) {
            Response::error("Unauthorized administrator access.", "UNAUTHORIZED", 401);
        }

        $pin = trim((string)$pin);
        if (empty($pin)) {
            Response::error(
                "Security PIN is required to authorize this action.",
                "PIN_REQUIRED",
                422
            );
        }

        if (!preg_match('/^\d{4,6}$/', $pin)) {
            Response::error(
                "Invalid security PIN format. PIN must be 4 to 6 numeric digits.",
                "INVALID_PIN_FORMAT",
                422
            );
        }

        // 1. Fetch user's stored PIN hash
        $stmt = $pdo->prepare("SELECT id, pin_hash, status, role FROM users WHERE id = :id LIMIT 1");
        $stmt->execute([':id' => $adminId]);
        $admin = $stmt->fetch();

        if (!$admin || $admin['role'] !== 'ADMIN') {
            Response::error("Administrator account not found.", "UNAUTHORIZED", 403);
        }

        if (empty($admin['pin_hash'])) {
            Response::error(
                "No security PIN has been configured for this administrator account. Please configure a PIN first in Security settings.",
                "PIN_NOT_SET",
                400
            );
        }

        // 2. Check recent failed PIN verification attempts for this specific admin account (lockout protection)
        // Rate-limiting is bound to adminId, so unrelated users sharing public IP are NEVER locked out!
        $recentFailures = 0;
        try {
            $lockStmt = $pdo->prepare("
                SELECT COUNT(*) 
                FROM activity_logs 
                WHERE user_id = :uid 
                  AND action = 'PIN_VERIFICATION_FAILED' 
                  AND created_at >= DATE_SUB(NOW(), INTERVAL 15 MINUTE)
            ");
            $lockStmt->execute([
                ':uid' => $adminId
            ]);
            $recentFailures = (int)$lockStmt->fetchColumn();

            if ($recentFailures >= self::MAX_FAILED_ATTEMPTS) {
                Response::error(
                    "Too many incorrect PIN attempts. Security lockout active for " . self::LOCKOUT_MINUTES . " minutes to protect your account. Please try again later.",
                    "PIN_LOCKED",
                    429
                );
            }
        } catch (Throwable $e) {
            error_log("Failed to check PIN lockout: " . $e->getMessage());
            $recentFailures = 0;
        }

        // 3. Cryptographic verification of candidate PIN
        if (!password_verify($pin, (string)$admin['pin_hash'])) {
            try {
                ActivityLogger::log($adminId, 'PIN_VERIFICATION_FAILED', 'USER', $adminId, [
                    'target_action'   => $actionName,
                    'failed_attempts' => $recentFailures + 1
                ]);
            } catch (Throwable $ignored) {}

            $remaining = self::MAX_FAILED_ATTEMPTS - ($recentFailures + 1);
            $msg = ($remaining > 0)
                ? "Incorrect security PIN. {$remaining} attempt(s) remaining before temporary lockout."
                : "Incorrect security PIN. Account locked for " . self::LOCKOUT_MINUTES . " minutes.";

            Response::error($msg, "INVALID_PIN", 403);
        }

        // 4. Log successful authorization
        try {
            ActivityLogger::log($adminId, 'PIN_VERIFIED', 'USER', $adminId, [
                'target_action' => $actionName
            ]);
        } catch (Throwable $ignored) {}

        return true;
    }
}
