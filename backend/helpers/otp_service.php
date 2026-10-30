<?php
/**
 * Centralized OTP Service Helper
 * Quizora 2.0 Backend
 *
 * Implements cryptographically secure 6-digit generation, BCrypt hash storage,
 * single-use invalidation, attempt limits, resend rate-limiting, and SMTP dispatch.
 * Plaintext OTP is NEVER stored and NEVER written to logs or returned in responses.
 */

declare(strict_types=1);

require_once __DIR__ . '/../config/constants.php';
require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../config/mailer.php';
require_once __DIR__ . '/response.php';
require_once __DIR__ . '/activity_logger.php';

class OtpService {

    /**
     * Allowed OTP purposes matching database enum.
     */
    public const ALLOWED_PURPOSES = [
        OTP_PURPOSE_REGISTRATION,
        OTP_PURPOSE_PASSWORD_RESET,
        OTP_PURPOSE_PIN_RESET,
        OTP_PURPOSE_PIN_CHANGE
    ];

    /**
     * Generate, store, and send an OTP via secure SMTP.
     *
     * @param string $email Recipient email
     * @param string $purpose Purpose constant (REGISTRATION, PASSWORD_RESET, PIN_RESET, PIN_CHANGE)
     * @param string $recipientName Display name for email body
     * @param PDO|null $externalPdo Optional active PDO transaction
     * @return bool True on successful send
     */
    public static function createAndSendOtp(
        string $email,
        string $purpose,
        string $recipientName = 'Student',
        ?PDO $externalPdo = null
    ): bool {
        $email = strtolower(trim($email));
        if (!in_array($purpose, self::ALLOWED_PURPOSES, true)) {
            throw new InvalidArgumentException("Invalid OTP purpose: {$purpose}");
        }

        $pdo = $externalPdo ?? Database::getConnection();

        try {
            // Check resend cooldown
            $recentStmt = $pdo->prepare("
                SELECT id, created_at
                FROM email_otps
                WHERE email = :email AND purpose = :purpose
                ORDER BY id DESC
                LIMIT 1
            ");
            $recentStmt->execute([
                ':email'   => $email,
                ':purpose' => $purpose
            ]);
            $recent = $recentStmt->fetch();

            if ($recent && (time() - strtotime($recent['created_at'])) < OTP_RESEND_COOLDOWN_SECONDS) {
                $waitSeconds = OTP_RESEND_COOLDOWN_SECONDS - (time() - strtotime($recent['created_at']));
                Response::error(
                    "Please wait {$waitSeconds} second(s) before requesting another code.",
                    "RATE_LIMITED",
                    429,
                    ['retry_after_seconds' => $waitSeconds]
                );
            }

            // Invalidate all previous unverified OTPs for this email and purpose
            $invalidateStmt = $pdo->prepare("
                UPDATE email_otps
                SET is_used = 1
                WHERE email = :email AND purpose = :purpose AND is_used = 0
            ");
            $invalidateStmt->execute([
                ':email'   => $email,
                ':purpose' => $purpose
            ]);

            // Cryptographically secure 6-digit generation (100000 - 999999)
            $otpCode = str_pad((string)random_int(100000, 999999), 6, '0', STR_PAD_LEFT);

            // Hash before storing (Plaintext OTP is never persisted)
            $otpHash = password_hash($otpCode, PASSWORD_BCRYPT);
            if ($otpHash === false) {
                throw new RuntimeException("Failed to hash security code.");
            }

            $expiresAt = date('Y-m-d H:i:s', time() + (OTP_EXPIRY_MINUTES * 60));

            // Insert new record with explicit timestamp
            $insertStmt = $pdo->prepare("
                INSERT INTO email_otps (email, otp_hash, purpose, is_used, attempt_count, expires_at, created_at)
                VALUES (:email, :otp_hash, :purpose, 0, 0, :expires_at, NOW())
            ");
            $insertStmt->execute([
                ':email'      => $email,
                ':otp_hash'   => $otpHash,
                ':purpose'    => $purpose,
                ':expires_at' => $expiresAt
            ]);

            $otpId = (int)$pdo->lastInsertId();
        } catch (PDOException $e) {
            error_log("OtpService database error: " . $e->getMessage());
            return false;
        }

        // Dispatch via Gmail SMTP
        $sent = Mailer::sendOtp($email, $otpCode, $recipientName, $purpose);

        if (!$sent) {
            // If email fails, invalidate this OTP immediately so broken state does not linger
            $failStmt = $pdo->prepare("UPDATE email_otps SET is_used = 1 WHERE id = :id");
            $failStmt->execute([':id' => $otpId]);
            return false;
        }

        return true;
    }

    /**
     * Verify an OTP candidate against stored hash.
     * Enforces purpose, expiration, single-use, and attempt throttling.
     *
     * @param string $email Recipient email
     * @param string $otpCandidate Candidate 6-digit code
     * @param string $purpose Purpose constant
     * @param bool $markAsUsed If true, atomically marks the OTP as used upon success
     * @return array ['success' => bool, 'otp_id' => int]
     */
    public static function verifyOtp(
        string $email,
        string $otpCandidate,
        string $purpose,
        bool $markAsUsed = true
    ): array {
        $email = strtolower(trim($email));
        $otpCandidate = trim($otpCandidate);

        if (!in_array($purpose, self::ALLOWED_PURPOSES, true)) {
            Response::error("Invalid verification purpose.", "INVALID_PURPOSE", 400);
        }

        if (!preg_match('/^\d{6}$/', $otpCandidate)) {
            Response::error("Verification code must be exactly 6 digits.", "INVALID_OTP_FORMAT", 422);
        }

        $pdo = Database::getConnection();

        // Fetch latest active OTP for this email and purpose
        $stmt = $pdo->prepare("
            SELECT id, otp_hash, is_used, attempt_count, expires_at
            FROM email_otps
            WHERE email = :email AND purpose = :purpose AND is_used = 0
            ORDER BY id DESC
            LIMIT 1
        ");
        $stmt->execute([
            ':email'   => $email,
            ':purpose' => $purpose
        ]);
        $row = $stmt->fetch();

        if (!$row) {
            Response::error(
                "No active verification code found or code already used. Please request a new code.",
                "OTP_NOT_FOUND",
                400
            );
        }

        $otpId = (int)$row['id'];

        // Check expiration
        if (strtotime($row['expires_at']) < time()) {
            // Auto mark expired code as used
            $pdo->prepare("UPDATE email_otps SET is_used = 1 WHERE id = :id")->execute([':id' => $otpId]);
            Response::error("Verification code has expired. Please request a new code.", "OTP_EXPIRED", 400);
        }

        // Check attempt count
        if ((int)$row['attempt_count'] >= OTP_MAX_ATTEMPTS) {
            $pdo->prepare("UPDATE email_otps SET is_used = 1 WHERE id = :id")->execute([':id' => $otpId]);
            Response::error(
                "Maximum verification attempts exceeded. Code has been invalidated. Please request a new code.",
                "OTP_MAX_ATTEMPTS",
                429
            );
        }

        // Verify hash
        if (!password_verify($otpCandidate, $row['otp_hash'])) {
            $pdo->prepare("UPDATE email_otps SET attempt_count = attempt_count + 1 WHERE id = :id")
                ->execute([':id' => $otpId]);
            
            $remaining = OTP_MAX_ATTEMPTS - ((int)$row['attempt_count'] + 1);
            Response::error(
                "Invalid verification code. " . ($remaining > 0 ? "{$remaining} attempt(s) remaining." : "Code invalidated."),
                "INVALID_OTP",
                400,
                ['remaining_attempts' => max(0, $remaining)]
            );
        }

        // Code is correct
        if ($markAsUsed) {
            $pdo->prepare("UPDATE email_otps SET is_used = 1 WHERE id = :id")->execute([':id' => $otpId]);
        }

        return [
            'success' => true,
            'otp_id'  => $otpId
        ];
    }
}
