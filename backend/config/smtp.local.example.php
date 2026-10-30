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
    'username'   => getenv('SMTP_USER') ?: (getenv('SMTP_USERNAME') ?: 'YOUR_GMAIL_ADDRESS@gmail.com'),
    'password'   => getenv('SMTP_PASS') ?: (getenv('SMTP_PASSWORD') ?: 'YOUR_16_CHAR_GMAIL_APP_PASSWORD'),
    'encryption' => getenv('SMTP_ENCRYPTION') ?: 'tls',
    'from_email' => getenv('SMTP_FROM_EMAIL') ?: (getenv('SMTP_FROM') ?: 'YOUR_GMAIL_ADDRESS@gmail.com'),
    'from_name'  => getenv('SMTP_FROM_NAME') ?: 'Quizora 2.0',
];
