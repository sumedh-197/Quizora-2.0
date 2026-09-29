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
}
