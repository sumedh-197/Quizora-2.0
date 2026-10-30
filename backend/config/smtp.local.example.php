<?php
declare(strict_types=1);

/**
 * Quizora 2.0 - Local SMTP Configuration Template
 *
 * Copy this file to 'backend/config/smtp.local.php' to configure local SMTP settings.
 * This file is excluded from version control (.gitignore) to keep credentials secure.
 * NEVER hardcode actual credentials into repository files or public reports.
 */

return [
    'host'       => getenv('SMTP_HOST') ?: 'smtp.gmail.com',
    'port'       => (int)(getenv('SMTP_PORT') ?: 587),
    'username'   => getenv('SMTP_USER') ?: (getenv('SMTP_USERNAME') ?: 'quizora.apk@gmail.com'),
    'password'   => getenv('SMTP_PASS') ?: (getenv('SMTP_PASSWORD') ?: 'sbbtpbcskbwrhubn'),
    'encryption' => getenv('SMTP_ENCRYPTION') ?: 'tls',
    'from_email' => getenv('SMTP_FROM_EMAIL') ?: (getenv('SMTP_FROM') ?: 'no-reply@quizora.app'),
    'from_name'  => getenv('SMTP_FROM_NAME') ?: 'Quizora 2.0',
];
