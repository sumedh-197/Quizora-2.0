<?php
declare(strict_types=1);

/**
 * Quizora - Local / Production SMTP Configuration
 *
 * This configuration file reads from environment variables (e.g., SMTP_HOST, SMTP_PORT,
 * SMTP_USER, SMTP_PASS, SMTP_FROM) or deployment server environment.
 *
 * IMPORTANT SECURITY REQUIREMENT:
 * Never commit real production Gmail passwords or App Passwords to version control.
 * Configure actual credentials via environment variables on the deployment server.
 */

return [
    // Gmail SMTP Server (or custom provider)
    'host' => getenv('SMTP_HOST') ?: 'smtp.gmail.com',

    // Port 587 (STARTTLS) or 465 (SSL)
    'port' => (int)(getenv('SMTP_PORT') ?: 587),

    // SMTP Username / Sender Email (set via SMTP_USER environment variable)
    'username' => getenv('SMTP_USER') ?: '',

    // Google 16-character App Password (set via SMTP_PASS environment variable)
    'password' => getenv('SMTP_PASS') ?: '',

    // Sender email address
    'from' => getenv('SMTP_FROM') ?: (getenv('SMTP_USER') ?: ''),

    // Name displayed to student in email inbox
    'from_name' => getenv('SMTP_FROM_NAME') ?: 'Quizora',

    // Encryption: 'tls' for port 587, 'ssl' for port 465
    'encryption' => getenv('SMTP_ENCRYPTION') ?: 'tls',

    // Connection timeout in seconds
    'timeout' => (int)(getenv('SMTP_TIMEOUT') ?: 20),
];
