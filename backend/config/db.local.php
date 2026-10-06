<?php
declare(strict_types=1);

/**
 * Quizora 2.0 - Local & Production Database Credentials
 *
 * Hosting: InfinityFree Shared Hosting
 * Control Panel (vPanel) / MySQL Details:
 * - MySQL Host:     sql109.epizy.com (Primary) / sql109.byetcluster.com (Fallback)
 * - MySQL Port:     3306
 * - MySQL Database: if0_43036101_quizora_db
 * - MySQL Username: if0_43036101
 * - MySQL Password: Enter your InfinityFree vPanel / hosting account password below.
 *
 * NOTE: InfinityFree shared hosting does NOT support system environment variables.
 * Configure your actual credentials directly in this file on the server.
 */

return [
    'host'     => getenv('DB_HOST') ?: 'sql109.epizy.com',
    'port'     => (int)(getenv('DB_PORT') ?: 3306),
    'dbname'   => getenv('DB_NAME') ?: 'if0_43036101_quizora_db',
    'username' => getenv('DB_USER') ?: 'if0_43036101',
    'password' => getenv('DB_PASS') ?: '',
];
