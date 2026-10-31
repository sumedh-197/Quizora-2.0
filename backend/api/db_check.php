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

    // Check key tables accessibility and record count via strict static queries
    $allowedTableQueries = [
        'classes'       => 'SELECT COUNT(*) FROM `classes`',
        'users'         => 'SELECT COUNT(*) FROM `users`',
        'email_otps'    => 'SELECT COUNT(*) FROM `email_otps`',
        'user_sessions' => 'SELECT COUNT(*) FROM `user_sessions`',
        'app_versions'  => 'SELECT COUNT(*) FROM `app_versions`',
        'tests'         => 'SELECT COUNT(*) FROM `tests`',
        'questions'     => 'SELECT COUNT(*) FROM `questions`',
    ];
    foreach ($allowedTableQueries as $t => $tSql) {
        try {
            $cntStmt = $pdo->query($tSql);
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
    $sessionFullColumns = [];
    try {
        $colStmt = $pdo->query("SHOW FULL COLUMNS FROM `user_sessions`");
        $cols = $colStmt->fetchAll();
        foreach ($cols as $c) {
            $sessionColumns[] = $c['Field'];
            $sessionFullColumns[$c['Field']] = [
                'type'    => $c['Type'] ?? null,
                'null'    => $c['Null'] ?? null,
                'default' => $c['Default'] ?? null,
                'extra'   => $c['Extra'] ?? null,
            ];
        }
    } catch (Throwable $ignored) {
    }

    // Inspect email_otps columns
    $otpFullColumns = [];
    try {
        $colStmt = $pdo->query("SHOW FULL COLUMNS FROM `email_otps`");
        $cols = $colStmt->fetchAll();
        foreach ($cols as $c) {
            $otpColumns[] = $c['Field'];
            $otpFullColumns[$c['Field']] = [
                'type'    => $c['Type'] ?? null,
                'null'    => $c['Null'] ?? null,
                'default' => $c['Default'] ?? null,
                'extra'   => $c['Extra'] ?? null,
            ];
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
    'configured'          => (!empty($mailerConfig['host']) && !empty($mailerConfig['username']) && !empty($mailerConfig['password'])),
    'source'              => $mailerConfig['source'] ?? 'UNKNOWN',
    'host'                => $mailerConfig['host'] ?? null,
    'port'                => $mailerConfig['port'] ?? null,
    'encryption'          => $mailerConfig['encryption'] ?? 'tls',
    'username_masked'     => !empty($mailerConfig['username']) ? substr($mailerConfig['username'], 0, 3) . '***@' . (explode('@', $mailerConfig['username'])[1] ?? 'masked') : null,
    'password_configured' => !empty($mailerConfig['password']),
    'password_length'     => $mailerConfig['raw_password_len'] ?? 0,
    'password_has_spaces' => $mailerConfig['password_had_spaces'] ?? false,
    'from_email'          => $mailerConfig['from_email'] ?? null,
    'from_name'           => $mailerConfig['from_name'] ?? null,
    'smtp_local_file'     => is_file(__DIR__ . '/../config/smtp.local.php') ? 'PRESENT' : 'MISSING',
    'openssl_installed'   => extension_loaded('openssl'),
];

// Optional live SMTP handshake and Google App Password verification test: GET /api/db_check.php?test_smtp=1
if (isset($_GET['test_smtp']) && $_GET['test_smtp'] === '1') {
    $smtpStatus['live_handshake_test'] = Mailer::testConnection();
}

$response = [
    'success'         => ($dbStatus === 'CONNECTED'),
    'database_status' => $dbStatus,
    'server_version'  => $serverVersion,
    'tables'          => $tableStats,
    'user_sessions_columns' => $sessionColumns,
    'user_sessions_schema'  => $sessionFullColumns,
    'email_otps_columns'    => $otpColumns,
    'email_otps_schema'     => $otpFullColumns,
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
