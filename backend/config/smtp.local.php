<?php

declare(strict_types=1);

/**
 * Quizora - Production SMTP Configuration
 *
 * Gmail SMTP configuration for Quizora OTP / email services.
 *
 * IMPORTANT:
 * - Use a Google App Password, NOT your normal Gmail password.
 * - Do not share the App Password with anyone.
 * - Do not upload this file to a public GitHub repository.
 */

return [

    /*
     * ============================================================
     * SMTP SERVER
     * ============================================================
     */

    // Gmail SMTP server
    'host' => 'smtp.gmail.com',

    // Gmail STARTTLS port
    'port' => 587,


    /*
     * ============================================================
     * SMTP LOGIN
     * ============================================================
     */

    // Your Gmail address
    'username' => 'quizora.apk@gmail.com',

    // Your 16-character Google App Password
    'password' => 'sbbtpbcskbwrhubn',


    /*
     * ============================================================
     * SENDER
     * ============================================================
     */

    // Email address students will receive mail from
    'from' => 'quizora.apk@gmail.com',

    // Name shown in the recipient's inbox
    'from_name' => 'Quizora 2.0',


    /*
     * ============================================================
     * SECURITY / ENCRYPTION
     * ============================================================
     */

    // Port 587 uses STARTTLS
    'encryption' => 'tls',


    /*
     * ============================================================
     * CONNECTION
     * ============================================================
     */

    // SMTP connection timeout in seconds
    'timeout' => 20,
];
