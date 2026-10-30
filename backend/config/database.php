<?php


declare(strict_types=1);

require_once __DIR__ . '/constants.php';

class Database
{
    private static ?PDO $instance = null;

    /**
     * Get the shared PDO database connection.
     */
    /**
     * Load raw database configuration from db.local.php and environment variables.
     */
    public static function getConfig(): array
    {
        $config = [];
        $localFile = __DIR__ . '/db.local.php';
        if (is_file($localFile)) {
            $localConfig = require $localFile;
            if (is_array($localConfig)) {
                $config = $localConfig;
            }
        }

        $host = !empty($config['host']) ? (string)$config['host'] : (getenv('DB_HOST') ?: 'gateway01.ap-southeast-1.prod.aws.tidbcloud.com');
        $port = !empty($config['port']) ? (int)$config['port'] : (int)(getenv('DB_PORT') ?: 4000);
        $dbname = !empty($config['dbname']) ? (string)$config['dbname'] : (getenv('DB_NAME') ?: 'quizora_db');
        $username = !empty($config['username']) ? (string)$config['username'] : (getenv('DB_USER') ?: 'u9HWQXhdZdAmYdB.root');

        $password = '';
        if (isset($config['password']) && (string)$config['password'] !== '') {
            $password = (string)$config['password'];
        } elseif (getenv('DB_PASS') !== false && getenv('DB_PASS') !== '') {
            $password = (string)getenv('DB_PASS');
        } elseif (getenv('DB_PASSWORD') !== false && getenv('DB_PASSWORD') !== '') {
            $password = (string)getenv('DB_PASSWORD');
        }

        return [
            'host'     => $host,
            'port'     => $port,
            'dbname'   => $dbname,
            'username' => $username,
            'password' => $password,
            'charset'  => 'utf8mb4'
        ];
    }

    /**
     * Get the shared PDO database connection.
     */
    public static function getConnection(bool $exitOnError = true): PDO
    {
        if (self::$instance instanceof PDO) {
            return self::$instance;
        }

        $config = self::getConfig();
        $primaryHost = $config['host'];
        $port = $config['port'];
        $dbName = $config['dbname'];
        $username = $config['username'];
        $password = $config['password'];
        $charset = $config['charset'];

        // Build list of candidate hosts to attempt (primary plus cluster aliases if on InfinityFree)
        $candidateHosts = [$primaryHost];
        if (strpos($primaryHost, 'sql109.') !== false) {
            foreach (['sql109.epizy.com', 'sql109.byetcluster.com'] as $alias) {
                if (!in_array($alias, $candidateHosts, true)) {
                    $candidateHosts[] = $alias;
                }
            }
        }

        $options = [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES => false,
            PDO::ATTR_PERSISTENT => false,
        ];

        // Safe MySQL driver connection timeout if supported by PHP runtime
        if (defined('PDO::MYSQL_ATTR_CONNECT_TIMEOUT')) {
            $options[PDO::MYSQL_ATTR_CONNECT_TIMEOUT] = 10;
        }

        $lastException = null;

        foreach ($candidateHosts as $host) {
            // Build DSN variations: with port and default port fallback
            $dsns = [];
            if ($port > 0) {
                $dsns[] = sprintf('mysql:host=%s;port=%d;dbname=%s;charset=%s', $host, $port, $dbName, $charset);
            }
            $dsns[] = sprintf('mysql:host=%s;dbname=%s;charset=%s', $host, $dbName, $charset);

            foreach ($dsns as $dsn) {
                try {
                    self::$instance = new PDO(
                        $dsn,
                        $username,
                        $password,
                        $options
                    );

                    // Safely ensure utf8mb4 encoding on the active session
                    try {
                        self::$instance->exec("SET NAMES utf8mb4");
                    } catch (Throwable $ignored) {
                    }

                    // Best-effort Asia/Kolkata (+05:30) timezone configuration to match application timezone
                    try {
                        self::$instance->exec("SET time_zone = '+05:30'");
                    } catch (Throwable $ignored) {
                    }

                    return self::$instance;

                } catch (PDOException $e) {
                    $lastException = $e;
                    error_log(
                        "Quizora DB connection failed to {$host}:{$port}/{$dbName} (user: {$username}): " .
                        $e->getMessage()
                    );
                }
            }
        }

        // If caller requested exception handling (e.g., diagnostics script)
        if (!$exitOnError && $lastException !== null) {
            throw $lastException;
        }

        // All candidate hosts failed
        http_response_code(500);
        header('Content-Type: application/json; charset=utf-8');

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

    /**
     * Prevent direct object creation.
     */
    private function __construct()
    {
    }

    /**
     * Prevent cloning.
     */
    private function __clone()
    {
    }
}
