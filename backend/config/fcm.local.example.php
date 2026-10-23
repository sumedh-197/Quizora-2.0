<?php
declare(strict_types=1);

/**
 * Quizora 2.0 - Firebase Cloud Messaging (FCM) Local Credentials Template
 *
 * CRITICAL INSTRUCTION FOR MANUAL CREATION:
 * 1. Do NOT paste markdown code fences or backtick characters into this file!
 * 2. This file must begin with <?php on line 1.
 * 3. Copy this file to 'backend/config/fcm.local.php' on your server:
 *    htdocs/Quizora/backend/config/fcm.local.php
 *
 * WHY A PHP FILE INSTEAD OF A RAW .JSON FILE?
 * On shared hosting (such as InfinityFree), environment variables are not supported,
 * and storing raw .json files inside the public web root carries a risk of accidental
 * disclosure if .htaccess rules are bypassed or disabled.
 * A .php configuration file is executed by PHP and will NEVER output plain text to a browser,
 * keeping your Google service account private key completely protected.
 *
 * This file is excluded from Git (.gitignore).
 * NEVER commit real keys or credentials to version control.
 */

return [
    'type'                        => 'service_account',
    'project_id'                  => 'quizora-e0c94',
    'private_key_id'              => 'YOUR_PRIVATE_KEY_ID_HERE',
    'private_key'                 => "-----BEGIN PRIVATE KEY-----\nYOUR_PRIVATE_KEY_HERE\n-----END PRIVATE KEY-----\n",
    'client_email'                => 'firebase-adminsdk-xxxxx@quizora-e0c94.iam.gserviceaccount.com',
    'client_id'                   => 'YOUR_CLIENT_ID_HERE',
    'auth_uri'                    => 'https://accounts.google.com/o/oauth2/auth',
    'token_uri'                   => 'https://oauth2.googleapis.com/token',
    'auth_provider_x509_cert_url' => 'https://www.googleapis.com/oauth2/v1/certs',
    'client_x509_cert_url'        => 'https://www.googleapis.com/robot/v1/metadata/x509/firebase-adminsdk-xxxxx%40quizora-e0c94.iam.gserviceaccount.com',
];
