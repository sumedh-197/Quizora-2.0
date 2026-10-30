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
 * In environments where environment variables are not used,
 * storing raw .json files inside the public web root carries a risk of accidental
 * disclosure if web server rules are bypassed.
 * A .php configuration file is executed by PHP and will NEVER output plain text to a browser,
 * keeping your Google service account private key completely protected.
 *
 * This file is excluded from Git (.gitignore).
 * NEVER commit real keys or credentials to version control.
 */

return [
    'type'                        => 'service_account',
    'project_id'                  => 'quizora-e0c94',
    'private_key_id'              => '8e2fb578e6b1bf220a51f54efea6038b3a31b7d5',
    'private_key'                 => "-----BEGIN PRIVATE KEY-----\nMIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQCcUHcOZzq9Kk3B\nHqoqWhCkFqlmX2V8a7ah9rdvRLqwDxGBzvs5JAEyZDwQPIaIpldsuRiROy6ufzfx\ngaJTNP8lFdwc+OPTAOtJ3epQ3DZH8s+0jmK1baCdynC4sFbCN5Qhi32XDMBQXGC/\nc4149Zi18YTXtqZEzKA3u8pUM/QJzaLVhZ06rybQbuev9ZH18GN2STkPhm0qf7n/\nSFPAbLmR7xwzrHreLJlg2xRKUwpmRoptsSWz+MREi9dI6pPX4QZgH8xa1NJVHbTx\npyElk55l6FrU4XTD9YxYJSfH9LuYpAt1l9qIgJF238NOgX1qhOym8WSUUBNjAMn8\nuVRLBpDRAgMBAAECggEAAWz4M1iIjrgUM20wkVWcP4k2SwZMFu5lpmHkER2AoU68\n4BObmIKCHolEn+Ozw4BWuCmSw68qj9m+EHuYQnokyNa+LiyMtDnRcOK3fTHvTo4P\nJrMHq6a79hkguLAr4BD5KVUUFy4SXQqaUQqzB881IP/akGFZ2uh9yQOt5BarzKZT\nZglUN/d1AdOVlv2mroq35KWm4ZOH9FTYqN8LLQBeY2Ds/o70al4sou1UsEDsSq1m\nwoj1MdRVG+A6GmtAc5hreDtcZztNf9TRIVUYz7TWTTsXacl0n35x8sQVT4Uaep6d\nVVRKmmAFH3QRRqH2LB5AgGWA6ThYrfkV0T7t4cpZQQKBgQDL528VQMTabKL6Z1x9\n0NN4z6IEQk2nC2X0JmTe6PVzXBvwThkO9P6HSq99a0e69ziAl7/MtbctKV0b3Gjg\niTfvZWUMi9Q0gOAqKakjcpU+4bSCwgNmz4sSPh72w7MtcGT8mneGwOrjTBSKYFpK\n3BoY6pfci7uZrgXiUgm1F6GdkQKBgQDEQF+bBkBcGODi6PgDYsjW5nwCLMbDzpQm\nouG9r03HEotIUDShI5yVuUgVW8DHGyunH/PD9b3GhWxurhZ82Ks4n88LQS/KMpP7\nxHEaZf1uyihFqQwdu9pPwOi0eX30B6N3j4ZTDEyGO1gaKNfA2zz1PTw/1W6ftKJ7\nYeDrGdkfQQKBgQDA+vbtPHGS8EKHj4/AHAYpTwnd0grAUE9b9YJ+Xij/12sx0hhx\nSXoj/ZF9uC0ZTKWTPwvt6QXGnmFa3w37hKMF1gb/Cs/6KQb/oJJN1EJgUymOn6Ss\nhzzuNREFJ07LcJaDZIY/aRJlsTm3hV2vgATLFCxKNY2F82fqPQ6m8AiroQKBgA2B\nWJL0hS1RUPiMi7S/8Y5IYjRMHImRB8T45IwHKlUOw6MAUf7c0oPDMmC15bhN+F0R\n59aObLbiq6maNVX2GyJUbQ0bOUyy2lgzFo14g05Cfy78CSdqrAVdAyaYTcCjXe52\nZAoHCKUcJF34fZB6BeHiiujhqTE4Xw4amD3Vk4mBAoGAQ0PLklXgXA0AToCa0r11\nXvcIJy+UjiGoh3n/o8PZGUdj2BI5J7MRzQ7T0GW44gu20uePHaBPu4x4y2hRWW66\nWW+qQL1czscjTCSkTdzxFZZpBCIOLvtlo8TArJi+wkGHaQ5w6gC9F0g/AjJwDga5\n2tXi5LtlfOkf78woanXhLYE=\n-----END PRIVATE KEY-----\n",
    'client_email'                => 'firebase-adminsdk-xxxxx@quizora-e0c94.iam.gserviceaccount.com',
    'client_id'                   => '112369212475666770442',
    'auth_uri'                    => 'https://accounts.google.com/o/oauth2/auth',
    'token_uri'                   => 'https://oauth2.googleapis.com/token',
    'auth_provider_x509_cert_url' => 'https://www.googleapis.com/oauth2/v1/certs',
    'client_x509_cert_url'        => 'https://www.googleapis.com/robot/v1/metadata/x509/firebase-adminsdk-fbsvc%40quizora-e0c94.iam.gserviceaccount.com',
];
