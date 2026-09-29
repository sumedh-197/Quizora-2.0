<?php
/**
 * Activity Logger Helper
 * Quizora 2.0 Backend
 *
 * Securely writes administrative and security events to activity_logs.
 * Never logs passwords, OTP codes, or authentication tokens.
 */

declare(strict_types=1);

require_once __DIR__ . '/../config/database.php';

class ActivityLogger {
    public static function log(
        ?int $userId,
        string $action,
        ?string $entityType = null,
        ?int $entityId = null,
        ?array $details = null
    ): void {
        try {
            $pdo = Database::getConnection();
            $ip = $_SERVER['REMOTE_ADDR'] ?? '127.0.0.1';
            $ua = substr($_SERVER['HTTP_USER_AGENT'] ?? 'Unknown', 0, 255);

            // Sanitise details to strictly strip sensitive key values
            $safeDetails = $details;
            if (is_array($safeDetails)) {
                $forbiddenKeys = [
                    'password', 'password_hash', 'current_password', 'new_password', 'old_password', 'confirm_password',
                    'otp', 'otp_code', 'token', 'session_token', 'session_token_hash',
                    'pin', 'pin_hash', 'current_pin', 'new_pin', 'old_pin', 'confirm_pin',
                    'auth', 'authorization', 'secret', 'app_password', 'private_key', 'api_key'
                ];
                foreach ($forbiddenKeys as $fKey) {
                    if (isset($safeDetails[$fKey])) {
                        unset($safeDetails[$fKey]);
                    }
                }
            }

            $jsonDetails = !empty($safeDetails) ? json_encode($safeDetails) : null;

            $stmt = $pdo->prepare("
                INSERT INTO activity_logs (user_id, action, entity_type, entity_id, details, ip_address, user_agent)
                VALUES (:user_id, :action, :entity_type, :entity_id, :details, :ip, :ua)
            ");
            $stmt->execute([
                ':user_id'     => $userId,
                ':action'      => $action,
                ':entity_type' => $entityType,
                ':entity_id'   => $entityId,
                ':details'     => $jsonDetails,
                ':ip'          => $ip,
                ':ua'          => $ua
            ]);
        } catch (Throwable $e) {
            error_log("Failed to log activity: " . $e->getMessage());
        }
    }
}
