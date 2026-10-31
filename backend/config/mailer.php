<?php
declare(strict_types=1);

require_once __DIR__ . '/constants.php';

class Mailer
{
    private const DEFAULT_HOST = 'smtp.gmail.com';
    private const DEFAULT_PORT = 587;
    private const DEFAULT_TIMEOUT = 20;

    /**
     * Send OTP email with purpose-aware subject and body.
     */
    public static function sendOtp(
        string $toEmail,
        string $otpCode,
        string $recipientName = 'Student',
        string $purpose = 'REGISTRATION'
    ): bool {
        $toEmail = trim($toEmail);
        $otpCode = trim($otpCode);
        $recipientName = trim($recipientName);

        if (!filter_var($toEmail, FILTER_VALIDATE_EMAIL)) {
            error_log('Mailer: Invalid recipient email.');
            return false;
        }

        if (!preg_match('/^\d{6}$/', $otpCode)) {
            error_log('Mailer: Invalid OTP format.');
            return false;
        }

        if ($recipientName === '') {
            $recipientName = 'Student';
        }

        // Prevent email-header/body injection.
        $recipientName = preg_replace('/[\r\n]+/', ' ', $recipientName);

        switch ($purpose) {
            case OTP_PURPOSE_PASSWORD_RESET:
                $subject = APP_NAME . ' - Password Reset Verification Code';
                $purposeTitle = 'Password Reset';
                $purposeDesc = 'We received a request to reset your ' . APP_NAME . ' account password.';
                break;

            case OTP_PURPOSE_PIN_RESET:
                $subject = APP_NAME . ' - Security PIN Reset Code';
                $purposeTitle = 'Security PIN Reset';
                $purposeDesc = 'We received a request to reset your ' . APP_NAME . ' security PIN.';
                break;

            case OTP_PURPOSE_PIN_CHANGE:
                $subject = APP_NAME . ' - Security PIN Change Code';
                $purposeTitle = 'Security PIN Change';
                $purposeDesc = 'We received a request to change your ' . APP_NAME . ' security PIN.';
                break;

            case OTP_PURPOSE_REGISTRATION:
            default:
                $subject = APP_NAME . ' - Email Verification OTP';
                $purposeTitle = 'Email Verification';
                $purposeDesc = 'Thank you for registering with ' . APP_NAME . '.';
                break;
        }

        $body =
            "Hello {$recipientName},\n\n" .
            "{$purposeDesc}\n\n" .
            "Your {$purposeTitle} OTP is:\n\n" .
            $otpCode . "\n\n" .
            "This OTP is valid for " . OTP_EXPIRY_MINUTES . " minutes and can be used only once.\n\n" .
            "If you did not request this action, please secure your account immediately or ignore this email.\n\n" .
            "Regards,\n" .
            APP_NAME . " Security Team";

        return self::send(
            $toEmail,
            $subject,
            $body
        );
    }

    /**
     * Send a plain-text email using Gmail SMTP.
     */
    public static function send(
        string $to,
        string $subject,
        string $body
    ): bool {
        $config = self::loadConfig();

        if (
            empty($config['host']) ||
            empty($config['username']) ||
            empty($config['password'])
        ) {
            error_log('Mailer: SMTP configuration is incomplete.');
            return false;
        }

        if (!filter_var($to, FILTER_VALIDATE_EMAIL)) {
            error_log('Mailer: Invalid recipient email.');
            return false;
        }

        if (
            preg_match('/[\r\n]/', $to) ||
            preg_match('/[\r\n]/', $subject)
        ) {
            error_log('Mailer: Invalid email header.');
            return false;
        }

        $host = (string)$config['host'];
        $port = (int)($config['port'] ?? self::DEFAULT_PORT);
        $username = (string)$config['username'];
        $password = (string)$config['password'];
        $from = (string)($config['from_email'] ?? ($config['from'] ?? ''));
        if (!filter_var($from, FILTER_VALIDATE_EMAIL)) {
            if (filter_var($username, FILTER_VALIDATE_EMAIL)) {
                $from = $username;
            } else {
                $from = 'no-reply@quizora.app';
            }
        }
        $fromName = (string)($config['from_name'] ?? APP_NAME . ' Support');
        $encryption = strtolower((string)($config['encryption'] ?? 'tls'));
        $timeout = max(
            5,
            (int)($config['timeout'] ?? self::DEFAULT_TIMEOUT)
        );

        if (!filter_var($from, FILTER_VALIDATE_EMAIL)) {
            error_log('Mailer: Invalid SMTP from address.');
            return false;
        }

        /*
         * Gmail & standard SMTP:
         * 587 = plain TCP + STARTTLS
         * 465 = implicit SSL
         */
        if ($port === 465 || $encryption === 'ssl' || $encryption === 'smtps') {
            $socketHost = 'ssl://' . $host;
        } else {
            $socketHost = 'tcp://' . $host;
        }

        $socket = null;

        try {
            $sslOptions = [
                'verify_peer' => true,
                'verify_peer_name' => true,
                'allow_self_signed' => false,
                'SNI_enabled' => true,
                'peer_name' => $host,
            ];

            foreach (['/etc/ssl/certs/ca-certificates.crt', '/etc/pki/tls/certs/ca-bundle.crt'] as $caBundle) {
                if (is_file($caBundle)) {
                    $sslOptions['cafile'] = $caBundle;
                    break;
                }
            }

            $context = stream_context_create([
                'ssl' => $sslOptions,
            ]);

            $errno = 0;
            $errstr = '';

            $socket = @stream_socket_client(
                $socketHost . ':' . $port,
                $errno,
                $errstr,
                $timeout,
                STREAM_CLIENT_CONNECT,
                $context
            );

            if ($socket === false && ($port === 587 || $encryption === 'tls' || $encryption === 'starttls')) {
                error_log("Mailer: Port 587 connection failed ({$errno} {$errstr}). Attempting SMTPS port 465 fallback...");
                $port = 465;
                $encryption = 'ssl';
                $socketHost = 'ssl://' . $host;
                $socket = @stream_socket_client(
                    $socketHost . ':' . $port,
                    $errno,
                    $errstr,
                    $timeout,
                    STREAM_CLIENT_CONNECT,
                    $context
                );
            }

            if ($socket === false) {
                error_log(
                    "Mailer: SMTP connection failed. " .
                    "Host={$host} Port={$port} Error={$errno} {$errstr}"
                );

                return false;
            }

            stream_set_timeout($socket, $timeout);

            /*
             * SMTP greeting
             */
            $response = self::readResponse($socket);

            if (!self::isExpectedCode($response, [220])) {
                error_log(
                    'Mailer: SMTP greeting rejected. ' .
                    self::safeResponse($response)
                );

                fclose($socket);
                return false;
            }

            /*
             * EHLO
             */
            $response = self::sendCommand(
                $socket,
                'EHLO ' . self::getLocalHostname()
            );

            if (!self::isExpectedCode($response, [250])) {
                error_log(
                    'Mailer: EHLO rejected. ' .
                    self::safeResponse($response)
                );

                fclose($socket);
                return false;
            }

            /*
             * STARTTLS for port 587 or explicit TLS encryption.
             */
            if ($port === 587 || $encryption === 'tls' || $encryption === 'starttls') {
                $response = self::sendCommand(
                    $socket,
                    'STARTTLS'
                );

                if (!self::isExpectedCode($response, [220])) {
                    error_log(
                        'Mailer: STARTTLS rejected. ' .
                        self::safeResponse($response)
                    );

                    fclose($socket);
                    return false;
                }

                $cryptoMethod = STREAM_CRYPTO_METHOD_TLS_CLIENT;
                if (defined('STREAM_CRYPTO_METHOD_TLSv1_2_CLIENT')) {
                    $cryptoMethod |= STREAM_CRYPTO_METHOD_TLSv1_2_CLIENT;
                }
                if (defined('STREAM_CRYPTO_METHOD_TLSv1_3_CLIENT')) {
                    $cryptoMethod |= STREAM_CRYPTO_METHOD_TLSv1_3_CLIENT;
                }

                $cryptoResult = @stream_socket_enable_crypto(
                    $socket,
                    true,
                    $cryptoMethod
                );

                if ($cryptoResult !== true) {
                    // Fallback to basic TLS client method
                    $cryptoResult = @stream_socket_enable_crypto(
                        $socket,
                        true,
                        STREAM_CRYPTO_METHOD_TLS_CLIENT
                    );
                }

                if ($cryptoResult !== true) {
                    $sslErr = openssl_error_string() ?: 'unknown error';
                    error_log(
                        'Mailer: Unable to establish SMTP TLS negotiation. OpenSSL: ' . $sslErr
                    );

                    fclose($socket);
                    return false;
                }

                /*
                 * EHLO again after TLS handshake.
                 */
                $response = self::sendCommand(
                    $socket,
                    'EHLO ' . self::getLocalHostname()
                );

                if (!self::isExpectedCode($response, [250])) {
                    error_log(
                        'Mailer: EHLO after TLS rejected. ' .
                        self::safeResponse($response)
                    );

                    fclose($socket);
                    return false;
                }
            }

            /*
             * Gmail authentication.
             *
             * smtp.gmail.com supports AUTH LOGIN.
             * The password must be a Google App Password.
             */
            $response = self::sendCommand(
                $socket,
                'AUTH LOGIN'
            );

            if (!self::isExpectedCode($response, [334])) {
                error_log(
                    'Mailer: SMTP AUTH LOGIN rejected. ' .
                    self::safeResponse($response)
                );

                fclose($socket);
                return false;
            }

            /*
             * Username
             */
            $response = self::sendCommand(
                $socket,
                base64_encode($username)
            );

            if (!self::isExpectedCode($response, [334])) {
                error_log(
                    'Mailer: SMTP username authentication rejected. ' .
                    self::safeResponse($response)
                );

                fclose($socket);
                return false;
            }

            /*
             * App Password
             *
             * IMPORTANT:
             * Never log this value.
             */
            $response = self::sendCommand(
                $socket,
                base64_encode($password)
            );

            if (!self::isExpectedCode($response, [235])) {
                error_log(
                    'Mailer: SMTP authentication failed. ' .
                    self::safeResponse($response)
                );

                fclose($socket);
                return false;
            }

            /*
             * MAIL FROM
             */
            $response = self::sendCommand(
                $socket,
                'MAIL FROM: <' . $from . '>'
            );

            if (!self::isExpectedCode($response, [250])) {
                error_log(
                    'Mailer: MAIL FROM rejected. ' .
                    self::safeResponse($response)
                );

                fclose($socket);
                return false;
            }

            /*
             * RCPT TO
             */
            $response = self::sendCommand(
                $socket,
                'RCPT TO: <' . $to . '>'
            );

            if (!self::isExpectedCode($response, [250, 251])) {
                error_log(
                    'Mailer: RCPT TO rejected. ' .
                    self::safeResponse($response)
                );

                fclose($socket);
                return false;
            }

            /*
             * DATA
             */
            $response = self::sendCommand(
                $socket,
                'DATA'
            );

            if (!self::isExpectedCode($response, [354])) {
                error_log(
                    'Mailer: DATA command rejected. ' .
                    self::safeResponse($response)
                );

                fclose($socket);
                return false;
            }

            /*
             * Build email headers.
             */
            $safeFromName = self::sanitizeHeaderValue($fromName);
            $safeSubject = self::sanitizeHeaderValue($subject);

            $headers = [];

            $headers[] =
                'From: ' .
                self::encodeHeaderName($safeFromName) .
                ' <' . $from . '>';

            $headers[] = 'To: <' . $to . '>';
            $headers[] = 'Subject: ' . self::encodeHeaderValue($safeSubject);
            $headers[] = 'Date: ' . gmdate('D, d M Y H:i:s') . ' +0000';
            $headers[] = 'Message-ID: <' . bin2hex(random_bytes(16)) . '@quizora>';
            $headers[] = 'MIME-Version: 1.0';
            $headers[] = 'Content-Type: text/plain; charset=UTF-8';
            $headers[] = 'Content-Transfer-Encoding: 8bit';

            /*
             * Normalize body.
             */
            $body = str_replace(["\r\n", "\r"], "\n", $body);

            /*
             * SMTP requires lines beginning with "." to be
             * dot-stuffed.
             */
            $body = preg_replace(
                '/^(\.)/m',
                '..',
                $body
            );

            $message =
                implode("\r\n", $headers) .
                "\r\n\r\n" .
                str_replace("\n", "\r\n", $body) .
                "\r\n.\r\n";

            $written = fwrite($socket, $message);

            if ($written === false) {
                error_log('Mailer: Failed to write email DATA.');
                fclose($socket);
                return false;
            }

            /*
             * Gmail final DATA response.
             */
            $response = self::readResponse($socket);

            if (!self::isExpectedCode($response, [250])) {
                error_log(
                    'Mailer: Email DATA rejected. ' .
                    self::safeResponse($response)
                );

                fclose($socket);
                return false;
            }

            /*
             * QUIT
             */
            self::sendCommand(
                $socket,
                'QUIT'
            );

            fclose($socket);

            return true;

        } catch (Throwable $e) {
            /*
             * Never expose SMTP credentials or OTP.
             */
            error_log(
                'Mailer exception: ' .
                $e->getMessage()
            );

            if (is_resource($socket)) {
                fclose($socket);
            }

            return false;
        }
    }

    /**
     * Load SMTP configuration.
     *
     * Priority:
     * 1. Environment variables (Render production: SMTP_HOST, SMTP_PORT, SMTP_USERNAME, SMTP_PASSWORD, etc.)
     * 2. smtp.local.php (local development fallback)
     *
     * Note: Google App Passwords copied with spaces (e.g. "abcd efgh ijkl mnop")
     * are automatically stripped of spaces to ensure successful AUTH LOGIN.
     */
    public static function loadConfig(): array
    {
        $localConfig = [];
        $localFile = __DIR__ . '/smtp.local.php';

        if (is_file($localFile)) {
            $loaded = require $localFile;
            if (is_array($loaded)) {
                $localConfig = $loaded;
            }
        }

        // Helper to read from getenv, $_ENV, $_SERVER, then localConfig fallback
        $readValue = static function (
            array $envNames,
            array $configKeys,
            ?string $default = null
        ) use ($localConfig): ?string {
            foreach ($envNames as $name) {
                $val = getenv($name);
                if ($val !== false && trim((string)$val) !== '') {
                    return trim((string)$val);
                }
                if (isset($_ENV[$name]) && trim((string)$_ENV[$name]) !== '') {
                    return trim((string)$_ENV[$name]);
                }
                if (isset($_SERVER[$name]) && trim((string)$_SERVER[$name]) !== '') {
                    return trim((string)$_SERVER[$name]);
                }
            }

            foreach ($configKeys as $key) {
                if (isset($localConfig[$key]) && trim((string)$localConfig[$key]) !== '') {
                    return trim((string)$localConfig[$key]);
                }
            }

            return $default;
        };

        $host = $readValue(
            ['SMTP_HOST', 'MAIL_HOST'],
            ['host'],
            self::DEFAULT_HOST
        );

        $port = (int)$readValue(
            ['SMTP_PORT', 'MAIL_PORT'],
            ['port'],
            (string)self::DEFAULT_PORT
        );

        $username = (string)$readValue(
            ['SMTP_USERNAME', 'SMTP_USER', 'MAIL_USERNAME', 'MAIL_USER'],
            ['username', 'user'],
            ''
        );

        $rawPassword = (string)$readValue(
            ['SMTP_PASSWORD', 'SMTP_PASS', 'MAIL_PASSWORD', 'MAIL_PASS'],
            ['password', 'pass'],
            ''
        );

        // Google App Passwords may contain spaces when generated (e.g., 'sbbt pbcsk bwrh ubn').
        // Gmail SMTP AUTH LOGIN requires the password without spaces.
        $password = str_replace(' ', '', trim($rawPassword));

        $fromEmail = (string)$readValue(
            ['SMTP_FROM_EMAIL', 'SMTP_FROM', 'MAIL_FROM_ADDRESS', 'MAIL_FROM'],
            ['from_email', 'from', 'from_address'],
            ''
        );

        if ($fromEmail === '' || !filter_var($fromEmail, FILTER_VALIDATE_EMAIL)) {
            if (filter_var($username, FILTER_VALIDATE_EMAIL)) {
                $fromEmail = $username;
            } else {
                $fromEmail = 'no-reply@quizora.app';
            }
        }

        $fromName = (string)$readValue(
            ['SMTP_FROM_NAME', 'MAIL_FROM_NAME'],
            ['from_name'],
            APP_NAME . ' Support'
        );

        $encryption = strtolower((string)$readValue(
            ['SMTP_ENCRYPTION', 'MAIL_ENCRYPTION'],
            ['encryption'],
            'tls'
        ));

        $timeout = max(
            5,
            (int)$readValue(
                ['SMTP_TIMEOUT', 'MAIL_TIMEOUT'],
                ['timeout'],
                (string)self::DEFAULT_TIMEOUT
            )
        );

        $hasEnvCreds = (!empty(getenv('SMTP_USERNAME')) || !empty($_ENV['SMTP_USERNAME']) || !empty($_SERVER['SMTP_USERNAME']));

        return [
            'host'              => (string)$host,
            'port'              => $port,
            'username'          => $username,
            'password'          => $password,
            'raw_password_len'  => strlen($rawPassword),
            'password_had_spaces' => strpos($rawPassword, ' ') !== false,
            'from'              => $fromEmail,
            'from_email'        => $fromEmail,
            'from_name'         => $fromName,
            'encryption'        => $encryption,
            'timeout'           => $timeout,
            'source'            => $hasEnvCreds ? 'ENVIRONMENT' : (!empty($localConfig) ? 'LOCAL_FILE' : 'NONE'),
        ];
    }

    /**
     * Safely test SMTP connectivity and credentials without sending an email.
     * Returns structured diagnostics. Never exposes passwords.
     */
    public static function testConnection(): array
    {
        $config = self::loadConfig();

        $result = [
            'configured'          => (!empty($config['host']) && !empty($config['username']) && !empty($config['password'])),
            'source'              => $config['source'] ?? 'UNKNOWN',
            'host'                => $config['host'] ?? null,
            'port'                => $config['port'] ?? null,
            'encryption'          => $config['encryption'] ?? 'tls',
            'username_masked'     => !empty($config['username']) ? substr($config['username'], 0, 3) . '***@' . (explode('@', $config['username'])[1] ?? 'masked') : null,
            'password_length'     => $config['raw_password_len'] ?? 0,
            'password_had_spaces' => $config['password_had_spaces'] ?? false,
            'socket_connected'    => false,
            'greeting_received'   => false,
            'starttls_negotiated' => false,
            'auth_status'         => 'NOT_ATTEMPTED',
            'diagnostic_message'  => null,
        ];

        if (!$result['configured']) {
            $result['diagnostic_message'] = 'SMTP configuration is incomplete. Check SMTP_HOST, SMTP_USERNAME, and SMTP_PASSWORD.';
            return $result;
        }

        $host = (string)$config['host'];
        $port = (int)$config['port'];
        $timeout = 10;
        $socketHost = ($port === 465 || $config['encryption'] === 'ssl' || $config['encryption'] === 'smtps')
            ? 'ssl://' . $host
            : 'tcp://' . $host;

        $sslOptions = [
            'verify_peer' => true,
            'verify_peer_name' => true,
            'allow_self_signed' => false,
            'SNI_enabled' => true,
            'peer_name' => $host,
        ];

        foreach (['/etc/ssl/certs/ca-certificates.crt', '/etc/pki/tls/certs/ca-bundle.crt'] as $caBundle) {
            if (is_file($caBundle)) {
                $sslOptions['cafile'] = $caBundle;
                break;
            }
        }

        $context = stream_context_create(['ssl' => $sslOptions]);
        $errno = 0;
        $errstr = '';

        $socket = @stream_socket_client(
            $socketHost . ':' . $port,
            $errno,
            $errstr,
            $timeout,
            STREAM_CLIENT_CONNECT,
            $context
        );

        if ($socket === false && ($port === 587 || $config['encryption'] === 'tls' || $config['encryption'] === 'starttls')) {
            $err587 = "[{$errno}] {$errstr}";
            $port = 465;
            $socketHost = 'ssl://' . $host;
            $socket = @stream_socket_client(
                $socketHost . ':' . $port,
                $errno,
                $errstr,
                $timeout,
                STREAM_CLIENT_CONNECT,
                $context
            );

            if ($socket !== false) {
                $result['fallback_to_port_465'] = true;
                $result['active_port'] = 465;
                $result['active_encryption'] = 'ssl';
            } else {
                $result['diagnostic_message'] = "SMTP socket connect failed on port 587 ({$err587}) and port 465 ([{$errno}] {$errstr}). Check Render network outbound rules.";
                return $result;
            }
        } elseif ($socket === false) {
            $result['diagnostic_message'] = "SMTP socket connect failed: [{$errno}] {$errstr}";
            return $result;
        }

        $result['socket_connected'] = true;
        stream_set_timeout($socket, $timeout);

        // 1. Greeting
        $greeting = self::readResponse($socket);
        if (!self::isExpectedCode($greeting, [220])) {
            $result['diagnostic_message'] = "SMTP greeting rejected: " . self::safeResponse($greeting);
            fclose($socket);
            return $result;
        }
        $result['greeting_received'] = true;

        // 2. EHLO
        $ehlo = self::sendCommand($socket, 'EHLO ' . self::getLocalHostname());
        if (!self::isExpectedCode($ehlo, [250])) {
            $result['diagnostic_message'] = "EHLO rejected: " . self::safeResponse($ehlo);
            fclose($socket);
            return $result;
        }

        // 3. STARTTLS
        if ($port === 587 || $config['encryption'] === 'tls' || $config['encryption'] === 'starttls') {
            $starttls = self::sendCommand($socket, 'STARTTLS');
            if (!self::isExpectedCode($starttls, [220])) {
                $result['diagnostic_message'] = "STARTTLS rejected: " . self::safeResponse($starttls);
                fclose($socket);
                return $result;
            }

            $cryptoMethod = STREAM_CRYPTO_METHOD_TLS_CLIENT;
            if (defined('STREAM_CRYPTO_METHOD_TLSv1_2_CLIENT')) {
                $cryptoMethod |= STREAM_CRYPTO_METHOD_TLSv1_2_CLIENT;
            }
            if (defined('STREAM_CRYPTO_METHOD_TLSv1_3_CLIENT')) {
                $cryptoMethod |= STREAM_CRYPTO_METHOD_TLSv1_3_CLIENT;
            }

            $cryptoResult = @stream_socket_enable_crypto($socket, true, $cryptoMethod);
            if ($cryptoResult !== true) {
                $cryptoResult = @stream_socket_enable_crypto($socket, true, STREAM_CRYPTO_METHOD_TLS_CLIENT);
            }

            if ($cryptoResult !== true) {
                $sslErr = openssl_error_string() ?: 'unknown error';
                $result['diagnostic_message'] = "STARTTLS crypto failed: {$sslErr}";
                fclose($socket);
                return $result;
            }
            $result['starttls_negotiated'] = true;

            $ehlo2 = self::sendCommand($socket, 'EHLO ' . self::getLocalHostname());
            if (!self::isExpectedCode($ehlo2, [250])) {
                $result['diagnostic_message'] = "EHLO after TLS rejected: " . self::safeResponse($ehlo2);
                fclose($socket);
                return $result;
            }
        } else {
            $result['starttls_negotiated'] = true;
        }

        // 4. AUTH LOGIN
        $authResp = self::sendCommand($socket, 'AUTH LOGIN');
        if (!self::isExpectedCode($authResp, [334])) {
            $result['auth_status'] = 'AUTH_LOGIN_REJECTED';
            $result['diagnostic_message'] = "AUTH LOGIN rejected: " . self::safeResponse($authResp);
            self::sendCommand($socket, 'QUIT');
            fclose($socket);
            return $result;
        }

        $userResp = self::sendCommand($socket, base64_encode($config['username']));
        if (!self::isExpectedCode($userResp, [334])) {
            $result['auth_status'] = 'USERNAME_REJECTED';
            $result['diagnostic_message'] = "Username rejected: " . self::safeResponse($userResp);
            self::sendCommand($socket, 'QUIT');
            fclose($socket);
            return $result;
        }

        $passResp = self::sendCommand($socket, base64_encode($config['password']));
        if (!self::isExpectedCode($passResp, [235])) {
            $result['auth_status'] = 'AUTHENTICATION_FAILED';
            $result['diagnostic_message'] = "Google App Password authentication failed (Code: " . self::safeResponse($passResp) . "). Verify 16-character Google App Password in Render SMTP_PASSWORD.";
            self::sendCommand($socket, 'QUIT');
            fclose($socket);
            return $result;
        }

        $result['auth_status'] = 'SUCCESS';
        $result['diagnostic_message'] = 'SMTP connection and Google App Password authenticated successfully with Gmail.';

        self::sendCommand($socket, 'QUIT');
        fclose($socket);
        return $result;
    }

    /**
     * Send an SMTP command and return the response.
     */
    private static function sendCommand(
        $socket,
        string $command
    ): string {
        $written = fwrite(
            $socket,
            $command . "\r\n"
        );

        if ($written === false) {
            return '';
        }

        return self::readResponse($socket);
    }

    /**
     * Read a complete SMTP response.
     */
    private static function readResponse($socket): string
    {
        $response = '';

        while (($line = fgets($socket, 515)) !== false) {
            $response .= $line;

            /*
             * SMTP multiline response:
             * 250-...
             * 250 ...
             *
             * Final response has a space at position 3.
             */
            if (
                strlen($line) >= 4 &&
                substr($line, 3, 1) === ' '
            ) {
                break;
            }
        }

        return trim($response);
    }

    /**
     * Validate SMTP response code.
     */
    private static function isExpectedCode(
        string $response,
        array $expectedCodes
    ): bool {
        if ($response === '') {
            return false;
        }

        if (!preg_match('/^(\d{3})[\s-]/', $response, $matches)) {
            return false;
        }

        $code = (int)$matches[1];

        return in_array($code, $expectedCodes, true);
    }

    /**
     * Remove CR/LF from header values.
     */
    private static function sanitizeHeaderValue(
        string $value
    ): string {
        return trim(
            preg_replace(
                '/[\r\n]+/',
                ' ',
                $value
            )
        );
    }

    /**
     * Encode UTF-8 header value.
     */
    private static function encodeHeaderValue(
        string $value
    ): string {
        if ($value === '') {
            return '';
        }

        if (preg_match('/[^\x20-\x7E]/', $value)) {
            return '=?UTF-8?B?' .
                base64_encode($value) .
                '?=';
        }

        return $value;
    }

    /**
     * Encode sender display name.
     */
    private static function encodeHeaderName(
        string $value
    ): string {
        return self::encodeHeaderValue($value);
    }

    /**
     * Get a safe hostname for EHLO.
     */
    private static function getLocalHostname(): string
    {
        $hostname = gethostname();

        if (
            !is_string($hostname) ||
            $hostname === '' ||
            strpos($hostname, '.') === false
        ) {
            return 'localhost.localdomain';
        }

        $hostname = preg_replace(
            '/[^a-zA-Z0-9.-]/',
            '',
            $hostname
        );

        return $hostname !== ''
            ? $hostname
            : 'localhost.localdomain';
    }

    /**
     * Return SMTP response without exposing credentials.
     */
    private static function safeResponse(
        string $response
    ): string {
        $response = trim($response);

        /*
         * Limit log length.
         */
        if (strlen($response) > 500) {
            $response = substr($response, 0, 500);
        }

        return $response;
    }
}
