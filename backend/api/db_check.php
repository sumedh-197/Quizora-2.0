<?php
/**
 * Database Diagnostic Health Check API
 * GET /api/db_check.php
 *
 * Verifies database connection, DNS resolution, and table accessibility.
 */

declare(strict_types=1);

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../config/mailer.php';
require_once __DIR__ . '/../helpers/response.php';

header('Content-Type: application/json; charset=utf-8');

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$config = Database::getConfig();
$host = $config['host'];
$port = $config['port'];
$dbname = $config['dbname'];
$username = $config['username'];
$hasPassword = !empty($config['password']);

$localFileExists = is_file(__DIR__ . '/../config/db.local.php');

// Test DNS resolution of configured target database host
$dnsResults = [];
if (!empty($host)) {
    $ip = gethostbyname($host);
    $dnsResults[$host] = ($ip !== $host) ? $ip : 'UNRESOLVED';
}

$dbStatus = 'UNKNOWN';
$errorMessage = null;
$classesCount = 0;

try {
    $pdo = Database::getConnection(false);
    $dbStatus = 'CONNECTED';

    $stmt = $pdo->query("SELECT COUNT(*) FROM classes");
    $classesCount = (int)$stmt->fetchColumn();

} catch (Throwable $e) {
    $dbStatus = 'FAILED';
    $errorMessage = $e->getMessage();
}

// Safe SMTP diagnostics check
$smtpReport = null;
$checkSmtp = isset($_GET['check_smtp']) && $_GET['check_smtp'] === '1';
if ($checkSmtp) {
    $testRecipient = (!empty($_GET['test_email']) && filter_var($_GET['test_email'], FILTER_VALIDATE_EMAIL))
        ? (string)$_GET['test_email']
        : null;
    $smtpReport = Mailer::testConnection($testRecipient);
} else {
    $smtpCfg = Mailer::loadConfig();
    $smtpReport = [
        'configured'        => (!empty($smtpCfg['username']) && !empty($smtpCfg['password'])),
        'host'              => (string)$smtpCfg['host'],
        'port'              => (int)$smtpCfg['port'],
        'user_configured'   => !empty($smtpCfg['username']),
        'pass_configured'   => !empty($smtpCfg['password']),
        'from_configured'   => !empty($smtpCfg['from']),
        'local_file_exists' => is_file(__DIR__ . '/../config/smtp.local.php'),
        'note'              => 'Append ?check_smtp=1 to test live SMTP handshake to smtp.gmail.com'
    ];
}

$response = [
    'success' => ($dbStatus === 'CONNECTED'),
    'database_status' => $dbStatus,
    'smtp_status' => $smtpReport,
    'diagnostics' => [
        'php_version'        => PHP_VERSION,
        'db_local_file'      => $localFileExists ? 'PRESENT' : 'MISSING',
        'host_configured'    => !empty($host),
        'port_configured'    => $port,
        'dbname_configured'  => !empty($dbname),
        'user_configured'    => !empty($username),
        'password_provided'  => $hasPassword,
        'dns_resolution'     => $dnsResults,
        'active_classes_in_db' => $classesCount
    ]
];

if ($errorMessage !== null) {
    $response['error_detail'] = "Database connection could not be established.";
}

echo json_encode($response, JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES);
