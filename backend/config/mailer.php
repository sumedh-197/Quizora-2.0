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
        $from = (string)($config['from'] ?? $username);
        $fromName = (string)($config['from_name'] ?? APP_NAME);
        $encryption = strtolower((string)($config['encryption'] ?? 'tls'));
        $timeout = max(
            5,
            (int)($config['timeout'] ?? self::DEFAULT_TIMEOUT)
        );

        if (!filter_var($username, FILTER_VALIDATE_EMAIL)) {
            error_log('Mailer: Invalid SMTP username.');
            return false;
        }

        if (!filter_var($from, FILTER_VALIDATE_EMAIL)) {
            error_log('Mailer: Invalid SMTP from address.');
            return false;
        }

        /*
         * Gmail:
         * 587 = plain TCP + STARTTLS
         * 465 = implicit SSL
         */
        if ($port === 465) {
            $socketHost = 'ssl://' . $host;
        } else {
            $socketHost = $host;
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

            if (is_file('/etc/ssl/certs/ca-certificates.crt')) {
                $sslOptions['cafile'] = '/etc/ssl/certs/ca-certificates.crt';
            } elseif (is_file(dirname(__DIR__) . '/certs/isrgrootx1.pem')) {
                $sslOptions['cafile'] = dirname(__DIR__) . '/certs/isrgrootx1.pem';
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
             * STARTTLS for port 587.
             */
            if ($port === 587 || $encryption === 'tls') {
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

                $cryptoResult = stream_socket_enable_crypto(
                    $socket,
                    true,
                    $cryptoMethod
                );

                if ($cryptoResult !== true) {
                    $lastErr = error_get_last();
                    error_log(
                        'Mailer: Unable to establish SMTP TLS. ' .
                        ($lastErr['message'] ?? 'handshake failed')
                    );

                    fclose($socket);
                    return false;
                }

                /*
                 * EHLO again after TLS.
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

            $fromDomain = 'quizora.app';
            if (strpos($from, '@') !== false) {
                $fromDomain = substr(strrchr($from, '@'), 1);
            }

            $headers[] =
                'From: ' .
                self::encodeHeaderName($safeFromName) .
                ' <' . $from . '>';

            $headers[] = 'To: <' . $to . '>';
            $headers[] = 'Reply-To: <' . $from . '>';
            $headers[] = 'Subject: ' . self::encodeHeaderValue($safeSubject);
            $headers[] = 'Date: ' . gmdate('D, d M Y H:i:s') . ' +0000';
            $headers[] = 'Message-ID: <' . bin2hex(random_bytes(16)) . '@' . $fromDomain . '>';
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
     * Load local SMTP configuration with resilient environment variable support.
     *
     * Priority:
     * 1. smtp.local.php (local development)
     * 2. Environment variables:
     *    - Username: SMTP_USER, SMTP_USERNAME
     *    - Password: SMTP_PASS, SMTP_PASSWORD
     *    - From: SMTP_FROM, SMTP_FROM_EMAIL
     *    - Host: SMTP_HOST (default: smtp.gmail.com)
     *    - Port: SMTP_PORT (default: 587)
     */
    public static function loadConfig(): array
    {
        $config = [];

        $localFile = __DIR__ . '/smtp.local.php';

        if (is_file($localFile)) {
            $localConfig = require $localFile;

            if (is_array($localConfig)) {
                $config = $localConfig;
            }
        }

        $host = !empty($config['host'])
            ? (string)$config['host']
            : (getenv('SMTP_HOST') ?: self::DEFAULT_HOST);

        $port = !empty($config['port'])
            ? (int)$config['port']
            : (int)(getenv('SMTP_PORT') ?: self::DEFAULT_PORT);

        $username = !empty($config['username'])
            ? (string)$config['username']
            : (getenv('SMTP_USER') ?: (getenv('SMTP_USERNAME') ?: ''));

        $password = !empty($config['password'])
            ? (string)$config['password']
            : (getenv('SMTP_PASS') ?: (getenv('SMTP_PASSWORD') ?: ''));

        $from = !empty($config['from'])
            ? (string)$config['from']
            : (!empty($config['from_email'])
                ? (string)$config['from_email']
                : (getenv('SMTP_FROM') ?: (getenv('SMTP_FROM_EMAIL') ?: $username)));

        $fromName = !empty($config['from_name'])
            ? (string)$config['from_name']
            : (getenv('SMTP_FROM_NAME') ?: APP_NAME . ' 2.0');

        $encryption = !empty($config['encryption'])
            ? (string)$config['encryption']
            : (getenv('SMTP_ENCRYPTION') ?: 'tls');

        $timeout = !empty($config['timeout'])
            ? (int)$config['timeout']
            : (int)(getenv('SMTP_TIMEOUT') ?: self::DEFAULT_TIMEOUT);

        return [
            'host'       => $host,
            'port'       => $port,
            'username'   => $username,
            'password'   => $password,
            'from'       => $from,
            'from_name'  => $fromName,
            'encryption' => $encryption,
            'timeout'    => max(5, $timeout),
        ];
    }

    /**
     * Diagnostic helper to test the SMTP conversation safely.
     * Never returns passwords or secrets.
     */
    public static function testConnection(?string $testRecipient = null): array
    {
        $config = self::loadConfig();

        $hasHost = !empty($config['host']);
        $hasUser = !empty($config['username']);
        $hasPass = !empty($config['password']);

        $report = [
            'success' => false,
            'smtp_configured' => ($hasHost && $hasUser && $hasPass),
            'diagnostics' => [
                'host'            => (string)$config['host'],
                'port'            => (int)$config['port'],
                'user_configured' => $hasUser,
                'pass_configured' => $hasPass,
                'from_configured' => !empty($config['from']),
                'tcp_connect'     => 'NOT_RUN',
                'greeting'        => 'NOT_RUN',
                'ehlo_initial'    => 'NOT_RUN',
                'starttls'        => 'NOT_RUN',
                'ehlo_post_tls'   => 'NOT_RUN',
                'auth'            => 'NOT_RUN',
                'message_accept'  => 'NOT_RUN',
            ],
            'last_code' => 0,
            'message' => ''
        ];

        if (!$report['smtp_configured']) {
            $report['message'] = 'SMTP configuration is incomplete. Check SMTP_USER and SMTP_PASS/SMTP_PASSWORD.';
            return $report;
        }

        $host = (string)$config['host'];
        $port = (int)$config['port'];
        $username = (string)$config['username'];
        $password = (string)$config['password'];
        $from = (string)$config['from'];
        $timeout = (int)$config['timeout'];

        $sslOptions = [
            'verify_peer' => true,
            'verify_peer_name' => true,
            'allow_self_signed' => false,
            'SNI_enabled' => true,
            'peer_name' => $host,
        ];
        if (is_file('/etc/ssl/certs/ca-certificates.crt')) {
            $sslOptions['cafile'] = '/etc/ssl/certs/ca-certificates.crt';
        }

        $context = stream_context_create(['ssl' => $sslOptions]);
        $errno = 0;
        $errstr = '';

        $socket = @stream_socket_client(
            $host . ':' . $port,
            $errno,
            $errstr,
            $timeout,
            STREAM_CLIENT_CONNECT,
            $context
        );

        if (!$socket) {
            $report['diagnostics']['tcp_connect'] = "FAILED: {$errno} {$errstr}";
            $report['message'] = "TCP connection to {$host}:{$port} failed.";
            return $report;
        }

        $report['diagnostics']['tcp_connect'] = 'CONNECTED';
        stream_set_timeout($socket, $timeout);

        // 1. Greeting
        $resp = self::readResponse($socket);
        if (!self::isExpectedCode($resp, [220])) {
            $report['diagnostics']['greeting'] = 'REJECTED: ' . self::safeResponse($resp);
            $report['message'] = 'SMTP greeting rejected.';
            fclose($socket);
            return $report;
        }
        $report['diagnostics']['greeting'] = '220 OK';

        // 2. Initial EHLO
        $resp = self::sendCommand($socket, 'EHLO ' . self::getLocalHostname());
        if (!self::isExpectedCode($resp, [250])) {
            $report['diagnostics']['ehlo_initial'] = 'REJECTED: ' . self::safeResponse($resp);
            $report['message'] = 'Initial EHLO rejected.';
            fclose($socket);
            return $report;
        }
        $report['diagnostics']['ehlo_initial'] = '250 OK';

        // 3. STARTTLS
        $resp = self::sendCommand($socket, 'STARTTLS');
        if (!self::isExpectedCode($resp, [220])) {
            $report['diagnostics']['starttls'] = 'REJECTED: ' . self::safeResponse($resp);
            $report['message'] = 'STARTTLS command rejected.';
            fclose($socket);
            return $report;
        }

        $cryptoMethod = STREAM_CRYPTO_METHOD_TLS_CLIENT;
        if (defined('STREAM_CRYPTO_METHOD_TLSv1_2_CLIENT')) {
            $cryptoMethod |= STREAM_CRYPTO_METHOD_TLSv1_2_CLIENT;
        }
        if (defined('STREAM_CRYPTO_METHOD_TLSv1_3_CLIENT')) {
            $cryptoMethod |= STREAM_CRYPTO_METHOD_TLSv1_3_CLIENT;
        }

        $cryptoResult = stream_socket_enable_crypto($socket, true, $cryptoMethod);
        if ($cryptoResult !== true) {
            $lastErr = error_get_last();
            $report['diagnostics']['starttls'] = 'TLS_HANDSHAKE_FAILED: ' . ($lastErr['message'] ?? 'handshake error');
            $report['message'] = 'TLS handshake negotiation failed.';
            fclose($socket);
            return $report;
        }
        $report['diagnostics']['starttls'] = 'TLS_ESTABLISHED';

        // 4. EHLO post TLS
        $resp = self::sendCommand($socket, 'EHLO ' . self::getLocalHostname());
        if (!self::isExpectedCode($resp, [250])) {
            $report['diagnostics']['ehlo_post_tls'] = 'REJECTED: ' . self::safeResponse($resp);
            $report['message'] = 'EHLO post-TLS rejected.';
            fclose($socket);
            return $report;
        }
        $report['diagnostics']['ehlo_post_tls'] = '250 OK';

        // 5. AUTH LOGIN
        $resp = self::sendCommand($socket, 'AUTH LOGIN');
        if (!self::isExpectedCode($resp, [334])) {
            $report['diagnostics']['auth'] = 'AUTH_LOGIN_REJECTED: ' . self::safeResponse($resp);
            $report['message'] = 'AUTH LOGIN command rejected.';
            fclose($socket);
            return $report;
        }

        $resp = self::sendCommand($socket, base64_encode($username));
        if (!self::isExpectedCode($resp, [334])) {
            $report['diagnostics']['auth'] = 'USERNAME_REJECTED: ' . self::safeResponse($resp);
            $report['message'] = 'SMTP username rejected.';
            fclose($socket);
            return $report;
        }

        $resp = self::sendCommand($socket, base64_encode($password));
        if (!self::isExpectedCode($resp, [235])) {
            $report['diagnostics']['auth'] = 'CREDENTIALS_REJECTED: ' . self::safeResponse($resp);
            $report['message'] = 'SMTP authentication failed. Verify Google App Password.';
            fclose($socket);
            return $report;
        }
        $report['diagnostics']['auth'] = '235 AUTHENTICATED';

        // 6. Test message delivery if recipient provided
        if (!empty($testRecipient) && filter_var($testRecipient, FILTER_VALIDATE_EMAIL)) {
            $resp = self::sendCommand($socket, 'MAIL FROM: <' . $from . '>');
            if (!self::isExpectedCode($resp, [250])) {
                $report['diagnostics']['message_accept'] = 'MAIL_FROM_REJECTED: ' . self::safeResponse($resp);
                fclose($socket);
                return $report;
            }

            $resp = self::sendCommand($socket, 'RCPT TO: <' . $testRecipient . '>');
            if (!self::isExpectedCode($resp, [250, 251])) {
                $report['diagnostics']['message_accept'] = 'RCPT_TO_REJECTED: ' . self::safeResponse($resp);
                fclose($socket);
                return $report;
            }

            $resp = self::sendCommand($socket, 'DATA');
            if (!self::isExpectedCode($resp, [354])) {
                $report['diagnostics']['message_accept'] = 'DATA_REJECTED: ' . self::safeResponse($resp);
                fclose($socket);
                return $report;
            }

            $fromDomain = 'quizora.app';
            if (strpos($from, '@') !== false) {
                $fromDomain = substr(strrchr($from, '@'), 1);
            }

            $msg = "From: Quizora 2.0 <{$from}>\r\n" .
                   "To: <{$testRecipient}>\r\n" .
                   "Subject: Quizora Diagnostic SMTP Test\r\n" .
                   "Date: " . gmdate('D, d M Y H:i:s') . " +0000\r\n" .
                   "Message-ID: <" . bin2hex(random_bytes(16)) . "@{$fromDomain}>\r\n" .
                   "MIME-Version: 1.0\r\n" .
                   "Content-Type: text/plain; charset=UTF-8\r\n\r\n" .
                   "This is an automated SMTP verification message from Quizora 2.0 backend.\r\n.\r\n";

            fwrite($socket, $msg);
            $resp = self::readResponse($socket);
            if (!self::isExpectedCode($resp, [250])) {
                $report['diagnostics']['message_accept'] = 'DATA_CONTENT_REJECTED: ' . self::safeResponse($resp);
                fclose($socket);
                return $report;
            }
            $report['diagnostics']['message_accept'] = '250 ACCEPTED';
        }

        self::sendCommand($socket, 'QUIT');
        fclose($socket);

        $report['success'] = true;
        $report['message'] = 'SMTP connection, STARTTLS handshake, and authentication succeeded.';
        return $report;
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
            $hostname === ''
        ) {
            return 'localhost';
        }

        $hostname = preg_replace(
            '/[^a-zA-Z0-9.-]/',
            '',
            $hostname
        );

        return $hostname !== ''
            ? $hostname
            : 'localhost';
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
