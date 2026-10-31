<?php
/**
 * Server-Side Validation Helper
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/response.php';

class Validator {
    public static function requireFields(array $input, array $requiredFields): void {
        $missing = [];
        foreach ($requiredFields as $field) {
            if (!isset($input[$field]) || trim((string)$input[$field]) === '') {
                $missing[] = $field;
            }
        }

        if (!empty($missing)) {
            Response::error(
                "Missing required field(s): " . implode(", ", $missing),
                "VALIDATION_ERROR",
                422,
                ['missing_fields' => $missing]
            );
        }
    }

    public static function validateEmail(string $email): string {
        $email = trim(filter_var($email, FILTER_SANITIZE_EMAIL));
        if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
            Response::error("Invalid email address format", "INVALID_EMAIL", 422);
        }
        return strtolower($email);
    }

    public static function validateMobile(string $mobile): string {
        $mobile = preg_replace('/[^0-9]/', '', $mobile);
        if (strlen($mobile) < 7 || strlen($mobile) > 15) {
            Response::error("Invalid mobile number format. Must be 7-15 digits.", "INVALID_MOBILE", 422);
        }
        return $mobile;
    }

    public static function validatePassword(string $password): void {
        if (strlen($password) < 6) {
            Response::error("Password must be at least 6 characters long", "WEAK_PASSWORD", 422);
        }
    }

    public static function getDeviceFingerprint(): ?string {
        $ua = $_SERVER['HTTP_USER_AGENT'] ?? null;
        if ($ua === null || trim((string)$ua) === '') {
            return null;
        }
        return substr(trim((string)$ua), 0, 255);
    }

    /**
     * Validates and sanitizes complaint image attachment URLs.
     * Enforces maximum of 3 attachments, safe pathing under uploads/complaints/,
     * and valid image extensions (jpeg, jpg, png, webp).
     *
     * @param array $input JSON request payload
     * @return array Array of sanitized relative attachment URLs (0 to 3 items)
     */
    public static function validateAttachmentUrls(array $input): array {
        $urls = [];
        if (isset($input['attachment_urls']) && is_array($input['attachment_urls'])) {
            foreach ($input['attachment_urls'] as $item) {
                if (is_string($item)) {
                    $trimmed = trim($item);
                    if ($trimmed !== '') {
                        $urls[] = $trimmed;
                    }
                }
            }
        } elseif (!empty($input['attachment_url']) && is_string($input['attachment_url'])) {
            $trimmed = trim($input['attachment_url']);
            if ($trimmed !== '') {
                $parts = explode(',', $trimmed);
                foreach ($parts as $p) {
                    $pt = trim($p);
                    if ($pt !== '') {
                        $urls[] = $pt;
                    }
                }
            }
        }

        if (count($urls) > 3) {
            Response::error(
                "Maximum limit reached: You can attach at most 3 images.",
                "ATTACHMENT_LIMIT_EXCEEDED",
                422
            );
        }

        $sanitized = [];
        foreach ($urls as $url) {
            $path = $url;
            if (preg_match('#^https?://[^/]+/(.*)$#i', $url, $m)) {
                $path = $m[1];
            }
            if (preg_match('#(uploads/complaints/[a-zA-Z0-9_\-\.]+\.(?:jpe?g|png|webp))$#i', $path, $pm)) {
                $path = $pm[1];
            }
            $path = ltrim($path, '/');

            if (strpos($path, '..') !== false || strpos($path, '\\') !== false) {
                Response::error("Invalid attachment URL: path traversal prohibited.", "INVALID_ATTACHMENT_URL", 422);
            }

            if (!preg_match('#^uploads/complaints/[a-zA-Z0-9_\-\.]+\.(jpe?g|png|webp)$#i', $path)) {
                Response::error("Invalid attachment URL: must be an uploaded complaint image (JPEG, PNG, or WebP).", "INVALID_ATTACHMENT_URL", 422);
            }

            $sanitized[] = $path;
        }

        return $sanitized;
    }
}
