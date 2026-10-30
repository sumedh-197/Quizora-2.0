<?php
declare(strict_types=1);

/**
 * Quizora 2.0 - TiDB Cloud configuration template.
 *
 * Copy this file to 'backend/config/db.local.php' for local development only.
 * Production credentials MUST be configured in Render environment variables.
 * Never commit real credentials to version control.
 */

return [
    'host'     => getenv('DB_HOST') ?: 'gateway01.ap-southeast-1.prod.aws.tidbcloud.com',
    'port'     => (int)(getenv('DB_PORT') ?: 4000),
    'dbname'   => getenv('DB_NAME') ?: 'quizora_db',
    'username' => getenv('DB_USER') ?: '',
    'password' => getenv('DB_PASS') ?: (getenv('DB_PASSWORD') ?: ''),
    'ssl_ca'   => getenv('DB_SSL_CA') ?: '/etc/ssl/certs/isrgrootx1.pem',
];
