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

        $host = (string)($config['host'] ?? (getenv('DB_HOST') ?: 'sql109.epizy.com'));
        $port = (int)($config['port'] ?? (getenv('DB_PORT') ?: 3306));
        $dbname = (string)($config['dbname'] ?? (getenv('DB_NAME') ?: 'if0_43036101_quizora_db'));
        $username = (string)($config['username'] ?? (getenv('DB_USER') ?: 'if0_43036101'));
        $password = (string)($config['password'] ?? (getenv('DB_PASS') !== false ? getenv('DB_PASS') : ''));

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
    public static function getConnection(): PDO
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
        if (str_contains($primaryHost, 'sql109.')) {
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
            PDO::ATTR_TIMEOUT => 7,
            PDO::MYSQL_ATTR_INIT_COMMAND => "SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci"
        ];

        $lastException = null;

        foreach ($candidateHosts as $host) {
            $dsn = sprintf(
                'mysql:host=%s;port=%d;dbname=%s;charset=%s',
                $host,
                $port,
                $dbName,
                $charset
            );

            try {
                self::$instance = new PDO(
                    $dsn,
                    $username,
                    $password,
                    $options
                );

                // Best-effort UTC timezone configuration
                try {
                    self::$instance->exec("SET time_zone = '+00:00'");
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
