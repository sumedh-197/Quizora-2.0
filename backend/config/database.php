<?php


declare(strict_types=1);

require_once __DIR__ . '/constants.php';

class Database
{
    private static ?PDO $instance = null;

    /**
     * Get the shared PDO database connection.
     */
    public static function getConnection(): PDO
    {
        if (self::$instance instanceof PDO) {
            return self::$instance;
        }

        $host = getenv('DB_HOST');

        if ($host === false || trim($host) === '') {
            $host = 'sql109.infinityfree.com';
        }

        $port = getenv('DB_PORT');

        if ($port === false || trim($port) === '') {
            $port = '3306';
        }

        $dbName = getenv('DB_NAME');

        if ($dbName === false || trim($dbName) === '') {
            $dbName = 'if0_43036101_quizora_db';
        }

        $username = getenv('DB_USER');

        if ($username === false || trim($username) === '') {
            $username = 'if0_43036101';
        }

        $password = getenv('DB_PASS');

        if ($password === false) {
            $password = '';
        }

        $charset = 'utf8mb4';

        /*
         * PDO DSN
         */
        $dsn = sprintf(
            'mysql:host=%s;port=%s;dbname=%s;charset=%s',
            $host,
            $port,
            $dbName,
            $charset
        );

        /*
         * PDO configuration
         */
        $options = [
            // Throw exceptions for database errors.
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,

            // Return database rows as associative arrays.
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,

            // Use native MySQL prepared statements.
            PDO::ATTR_EMULATE_PREPARES => false,

            // Keep connection persistent only for current PHP request.
            PDO::ATTR_PERSISTENT => false,

            // Connection timeout (seconds) to prevent gateway 502/504 hangs on shared hosting
            PDO::ATTR_TIMEOUT => 7,

            // MySQL connection initialization: set charset
            PDO::MYSQL_ATTR_INIT_COMMAND => "SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci"
        ];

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
                // Timezone table or permission restricted on shared hosting, continue
            }

            return self::$instance;

        } catch (PDOException $e) {

            /*
             * NEVER expose:
             * - DB username
             * - DB password
             * - DSN
             * - stack trace
             * - filesystem path
             *
             * to the Android/client application.
             */

            error_log(
                'Quizora DB connection failed: ' .
                $e->getMessage()
            );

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
