<?php
/**
 * Database Diagnostic Health Check API
 * GET /api/db_check.php
 *
 * Verifies MySQL connection, DNS resolution, and table accessibility on InfinityFree.
 */

declare(strict_types=1);

require_once __DIR__ . '/../config/database.php';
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

// Test DNS resolution of target MySQL hosts
$dnsResults = [];
foreach (['sql109.epizy.com', 'sql109.byetcluster.com', 'sql109.infinityfree.com'] as $h) {
    $ip = gethostbyname($h);
    $dnsResults[$h] = ($ip !== $h) ? $ip : 'UNRESOLVED';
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

$response = [
    'success' => ($dbStatus === 'CONNECTED'),
    'database_status' => $dbStatus,
    'diagnostics' => [
        'php_version'        => PHP_VERSION,
        'db_local_file'      => $localFileExists ? 'PRESENT' : 'MISSING',
        'configured_host'    => $host,
        'configured_port'    => $port,
        'configured_dbname'  => $dbname,
        'configured_user'    => $username,
        'password_provided'  => $hasPassword,
        'dns_resolution'     => $dnsResults,
        'active_classes_in_db' => $classesCount
    ]
];

if ($errorMessage !== null) {
    $response['error_detail'] = "Database connection could not be established.";
}

echo json_encode($response, JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES);
