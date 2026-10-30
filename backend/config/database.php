<?php
declare(strict_types=1);

require_once __DIR__ . '/constants.php';

class Database
{
    private static ?PDO $instance = null;

    /**
     * Read database configuration.
     * TiDB Cloud is the only supported database provider.
     */
    public static function getConfig(): array
    {
        $localConfig = [];
        $localFile = __DIR__ . '/db.local.php';

        if (is_file($localFile)) {
            $loaded = require $localFile;

            if (is_array($loaded)) {
                $localConfig = $loaded;
            }
        }

        // Environment variables take priority over local configuration.
        $readValue = static function (
            string $envName,
            string $configKey,
            ?string $default = null
        ) use ($localConfig): ?string {
            $envValue = getenv($envName);

            if ($envValue !== false && trim((string)$envValue) !== '') {
                return trim((string)$envValue);
            }

            if (
                isset($localConfig[$configKey]) &&
                trim((string)$localConfig[$configKey]) !== ''
            ) {
                return trim((string)$localConfig[$configKey]);
            }

            return $default;
        };

        $host = $readValue(
            'DB_HOST',
            'host',
            'gateway01.ap-southeast-1.prod.aws.tidbcloud.com'
        );

        $port = (int)($readValue('DB_PORT', 'port', '4000'));

        $dbname = $readValue('DB_NAME', 'dbname', 'quizora_db');

        $username = $readValue('DB_USER', 'username');

        $password = $readValue('DB_PASS', 'password');

        if ($password === null || $password === '') {
            $password = $readValue('DB_PASSWORD', 'password');
        }

        // Certificate path inside the Docker container.
        $sslCa = $readValue(
            'DB_SSL_CA',
            'ssl_ca',
            '/etc/ssl/certs/isrgrootx1.pem'
        );

        if (!$host || !$dbname || !$username || !$password) {
            throw new RuntimeException(
                'Database configuration is incomplete. Check DB_HOST, DB_NAME, DB_USER and DB_PASS/DB_PASSWORD.'
            );
        }

        if ($port !== 4000) {
            throw new RuntimeException(
                'Invalid TiDB port. TiDB Cloud connection must use port 4000.'
            );
        }

        return [
            'host'     => $host,
            'port'     => $port,
            'dbname'   => $dbname,
            'username' => $username,
            'password' => $password,
            'charset'  => 'utf8mb4',
            'ssl_ca'   => $sslCa
        ];
    }

    /**
     * Get the shared PDO connection.
     */
    public static function getConnection(bool $exitOnError = true): PDO
    {
        if (self::$instance instanceof PDO) {
            return self::$instance;
        }

        try {
            $config = self::getConfig();

            if (!extension_loaded('pdo_mysql')) {
                throw new RuntimeException(
                    'PHP pdo_mysql extension is not installed.'
                );
            }

            if (
                !defined('PDO::MYSQL_ATTR_SSL_CA') ||
                !defined('PDO::MYSQL_ATTR_SSL_VERIFY_SERVER_CERT')
            ) {
                throw new RuntimeException(
                    'PDO MySQL SSL certificate verification options are unavailable.'
                );
            }

            // Resolve CA certificate path: configured path -> local certs dir -> system CA bundle
            $caFile = $config['ssl_ca'];
            if (!is_file($caFile) || !is_readable($caFile)) {
                $candidates = [
                    dirname(__DIR__) . '/certs/isrgrootx1.pem',
                    '/etc/ssl/certs/ca-certificates.crt',
                ];
                $resolved = null;
                foreach ($candidates as $cand) {
                    if (is_file($cand) && is_readable($cand)) {
                        $resolved = $cand;
                        break;
                    }
                }
                if ($resolved !== null) {
                    $caFile = $resolved;
                } else {
                    throw new RuntimeException(
                        'TiDB CA certificate is missing or unreadable. Check DB_SSL_CA and Docker certificate installation.'
                    );
                }
            }

            $dsn = sprintf(
                'mysql:host=%s;port=%d;dbname=%s;charset=%s',
                $config['host'],
                $config['port'],
                $config['dbname'],
                $config['charset']
            );

            $options = [
                PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                PDO::ATTR_EMULATE_PREPARES => false,
                PDO::ATTR_PERSISTENT => false,

                // Enable TLS and verify the TiDB server certificate.
                PDO::MYSQL_ATTR_SSL_CA => $caFile,
                PDO::MYSQL_ATTR_SSL_VERIFY_SERVER_CERT => true
            ];

            if (defined('PDO::MYSQL_ATTR_CONNECT_TIMEOUT')) {
                $options[PDO::MYSQL_ATTR_CONNECT_TIMEOUT] = 10;
            }

            self::$instance = new PDO(
                $dsn,
                $config['username'],
                $config['password'],
                $options
            );

            // Configure connection character set.
            self::$instance->exec("SET NAMES utf8mb4");

            // Configure application timezone.
            self::$instance->exec("SET time_zone = '+05:30'");

            return self::$instance;

        } catch (Throwable $e) {
            self::$instance = null;

            // Never log database username, password, or connection credentials.
            error_log(
                'Quizora TiDB connection error: ' . $e->getMessage()
            );

            if (!$exitOnError) {
                throw $e;
            }

            if (!headers_sent()) {
                http_response_code(500);
                header('Content-Type: application/json; charset=utf-8');
            }

            echo json_encode(
                [
                    'success' => false,
                    'message' => 'Service temporarily unavailable. Unable to connect to database.',
                    'error_code' => 'DB_CONNECTION_ERROR',
                    'data' => null
                ],
                JSON_UNESCAPED_SLASHES
            );

            exit;
        }
    }

    private function __construct()
    {
    }

    private function __clone()
    {
    }
}
