
<?php

declare(strict_types=1);

/**
 * Quizora 2.0 - TiDB Cloud configuration example.
 *
 * Never commit real database credentials in this example file.
 * Production credentials should be configured in Render environment variables.
 */

return [
    'host'     => 'gateway01.ap-southeast-1.prod.aws.tidbcloud.com',
    'port'     => 4000,
    'dbname'   => 'quizora_db',

    // Set your actual TiDB username/password privately.
    'username' => 'u9HWQXhdZdAmYdB.root',
    'password' => 'sioDySbO4IZIq73Z',

    // Certificate path inside the Docker container.
    'ssl_ca'   => '/etc/ssl/certs/isrgrootx1.pem',
];
