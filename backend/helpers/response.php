<?php
/**
 * Standard JSON Response Formatter & Error Catcher
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/../config/constants.php';

// Disable default PHP error output to prevent leakage of filesystem paths/traces
ini_set('display_errors', '0');
ini_set('display_startup_errors', '0');
error_reporting(E_ALL);

class Response {
    public static function init(): void {
        header("Content-Type: application/json; charset=UTF-8");
        header("X-Content-Type-Options: nosniff");
        header("X-Frame-Options: DENY");
        header("X-XSS-Protection: 1; mode=block");

        // CORS headers
        $origin = $_SERVER['HTTP_ORIGIN'] ?? '*';
        header("Access-Control-Allow-Origin: " . CORS_ALLOWED_ORIGIN);
        header("Access-Control-Allow-Methods: GET, POST, OPTIONS");
        header("Access-Control-Allow-Headers: Content-Type, Authorization, X-Requested-With");

        // Handle preflight OPTIONS
        if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
            http_response_code(200);
            exit;
        }
    }

    public static function success(string $message = "Operation completed successfully", $data = null, int $statusCode = 200): void {
        http_response_code($statusCode);
        echo json_encode([
            'success' => true,
            'message' => $message,
            'data' => $data ?? (object)[]
        ], JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
        exit;
    }

    public static function error(string $message, string $errorCode = 'BAD_REQUEST', int $statusCode = 400, $data = null): void {
        http_response_code($statusCode);
        echo json_encode([
            'success' => false,
            'message' => $message,
            'error_code' => $errorCode,
            'data' => $data
        ], JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
        exit;
    }

    public static function getJsonInput(): array {
        $raw = file_get_contents('php://input');
        if (empty($raw)) {
            return [];
        }
        $data = json_decode($raw, true);
        if (json_last_error() !== JSON_ERROR_NONE) {
            self::error("Invalid JSON payload in request body", "INVALID_JSON", 400);
        }
        return is_array($data) ? $data : [];
    }
}

// Global Exception Handler
set_exception_handler(function (Throwable $e) {
    error_log("[Uncaught Exception] " . $e->getMessage() . " at " . $e->getFile() . ":" . $e->getLine());
    http_response_code(500);
    echo json_encode([
        'success' => false,
        'message' => 'An internal server error occurred. Please contact the administrator.',
        'error_code' => 'INTERNAL_SERVER_ERROR',
        'data' => null
    ], JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
    exit;
});

// Global Error Handler for non-fatal PHP errors
set_error_handler(function (int $errno, string $errstr, string $errfile, int $errline): bool {
    if (!(error_reporting() & $errno)) {
        return false;
    }
    error_log("[PHP Error {$errno}] {$errstr} in {$errfile} on line {$errline}");
    if ($errno === E_USER_ERROR || $errno === E_RECOVERABLE_ERROR) {
        Response::error("A server error occurred. Please contact administrator.", "INTERNAL_SERVER_ERROR", 500);
    }
    return true;
});

// Global Shutdown Function for fatal errors
register_shutdown_function(function (): void {
    $error = error_get_last();
    if ($error !== null && in_array($error['type'], [E_ERROR, E_PARSE, E_CORE_ERROR, E_COMPILE_ERROR], true)) {
        error_log("[Fatal PHP Error] {$error['message']} in {$error['file']} on line {$error['line']}");
        if (!headers_sent()) {
            http_response_code(500);
            header("Content-Type: application/json; charset=UTF-8");
            echo json_encode([
                'success' => false,
                'message' => 'An unexpected server error occurred.',
                'error_code' => 'FATAL_ERROR',
                'data' => null
            ], JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
        }
    }
});

// Initialize headers
Response::init();
