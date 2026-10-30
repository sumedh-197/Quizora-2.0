<?php
/**
 * Database & Mailer Health Diagnostics API
 * GET /api/db_check.php
 *
 * Verifies TiDB database connection, core auth tables, and SMTP mailer readiness.
 * STRICT SECURITY: Never exposes passwords, secret tokens, or sensitive credentials.
 */

declare(strict_types=1);

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../config/mailer.php';
require_once __DIR__ . '/../helpers/response.php';

header('Content-Type: application/json; charset=utf-8');

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$dbStatus = 'UNKNOWN';
$dbError = null;
$serverVersion = null;
$tableStats = [];
$sessionColumns = [];
$otpColumns = [];
$classesCount = 0;
$usersCount = 0;

try {
    $pdo = Database::getConnection(false);
    $dbStatus = 'CONNECTED';

    // Query MySQL / TiDB version
    $verStmt = $pdo->query("SELECT VERSION()");
    $serverVersion = $verStmt ? (string)$verStmt->fetchColumn() : 'Unknown';

    // Check key tables accessibility and record count
    $coreTables = ['classes', 'users', 'email_otps', 'user_sessions', 'app_versions', 'tests', 'questions'];
    foreach ($coreTables as $t) {
        try {
            $cntStmt = $pdo->query("SELECT COUNT(*) FROM `{$t}`");
            $tableStats[$t] = [
                'exists' => true,
                'row_count' => (int)$cntStmt->fetchColumn()
            ];
        } catch (Throwable $tErr) {
            $tableStats[$t] = [
                'exists' => false,
                'error' => 'Table not accessible'
            ];
        }
    }

    // Inspect user_sessions columns
    try {
        $colStmt = $pdo->query("SHOW COLUMNS FROM `user_sessions`");
        $cols = $colStmt->fetchAll();
        foreach ($cols as $c) {
            $sessionColumns[] = $c['Field'];
        }
    } catch (Throwable $ignored) {
    }

    // Inspect email_otps columns
    try {
        $colStmt = $pdo->query("SHOW COLUMNS FROM `email_otps`");
        $cols = $colStmt->fetchAll();
        foreach ($cols as $c) {
            $otpColumns[] = $c['Field'];
        }
    } catch (Throwable $ignored) {
    }

    $classesCount = $tableStats['classes']['row_count'] ?? 0;
    $usersCount = $tableStats['users']['row_count'] ?? 0;

} catch (Throwable $e) {
    $dbStatus = 'FAILED';
    $dbError = "Database connection could not be established.";
    error_log("db_check.php DB Error: " . $e->getMessage());
}

// Mailer configuration readiness (safe diagnostics - no passwords)
$mailerConfig = Mailer::loadConfig();
$smtpStatus = [
    'configured'     => (!empty($mailerConfig['host']) && !empty($mailerConfig['username']) && !empty($mailerConfig['password'])),
    'host'           => $mailerConfig['host'] ?? null,
    'port'           => $mailerConfig['port'] ?? null,
    'encryption'     => $mailerConfig['encryption'] ?? 'tls',
    'has_username'   => !empty($mailerConfig['username']),
    'has_password'   => !empty($mailerConfig['password']),
    'from_email'     => $mailerConfig['from_email'] ?? null,
    'from_name'      => $mailerConfig['from_name'] ?? null,
    'smtp_local_file'=> is_file(__DIR__ . '/../config/smtp.local.php') ? 'PRESENT' : 'MISSING',
];

$response = [
    'success'         => ($dbStatus === 'CONNECTED'),
    'database_status' => $dbStatus,
    'server_version'  => $serverVersion,
    'tables'          => $tableStats,
    'user_sessions_columns' => $sessionColumns,
    'email_otps_columns'    => $otpColumns,
    'smtp_status'     => $smtpStatus,
    'diagnostics'     => [
        'php_version'            => PHP_VERSION,
        'app_env'                => APP_ENV,
        'active_classes_count'   => $classesCount,
        'registered_users_count' => $usersCount,
    ]
];

if ($dbError !== null) {
    $response['error_detail'] = $dbError;
}

echo json_encode($response, JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES);
