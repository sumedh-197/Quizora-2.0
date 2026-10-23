<?php
/**
 * Firebase Cloud Messaging (FCM) HTTP v1 Sender
 * Quizora 2.0 Backend
 *
 * Implements official Google OAuth 2.0 JWT exchange and FCM HTTP v1 message delivery
 * using standard PHP OpenSSL and cURL extensions.
 * Requires zero external Composer dependencies, compatible with standard and shared hosting.
 */

declare(strict_types=1);

require_once __DIR__ . '/../config/constants.php';
require_once __DIR__ . '/../config/database.php';

class FcmSender {

    private static ?string $cachedAccessToken = null;
    private static int $cachedTokenExpiresAt = 0;
    private static ?string $lastSendError = null;

    /**
     * Checks if Firebase service account credentials are provided via file, local PHP config, or environment.
     */
    public static function isConfigured(): bool {
        return self::getCredentialsData() !== null;
    }

    /**
     * Retrieves the configured service account credentials file path.
     */
    public static function getCredentialsPath(): string {
        if (defined('FCM_CREDENTIALS_FILE') && !empty(FCM_CREDENTIALS_FILE)) {
            return (string)FCM_CREDENTIALS_FILE;
        }
        return __DIR__ . '/../config/firebase_service_account.json';
    }

    /**
     * Extracts and validates the Google Service Account credentials array.
     * Supports:
     * 1. Local PHP config: backend/config/fcm.local.php (Safest on shared hosting without env support)
     * 2. Physical JSON file located outside the public web root (if accessible)
     * 3. Configured JSON file in backend/config/firebase_service_account.json
     * 4. Direct JSON environment variables
     */
    public static function getCredentialsData(?string &$resolvedSource = null): ?array {
        $resolvedSource = 'none';

        // 1. Local PHP configuration file: backend/config/fcm.local.php
        // Follows the same pattern as db.local.php and smtp.local.php.
        // PHP files are never dumped as plaintext if .htaccess fails or is bypassed.
        $localFile = __DIR__ . '/../config/fcm.local.php';
        if (is_file($localFile)) {
            $rawContent = @file_get_contents($localFile);

            // Case A: User pasted raw service account JSON directly into fcm.local.php
            if ($rawContent && (str_starts_with(ltrim($rawContent), '{') || !str_contains($rawContent, '<?php'))) {
                $jsonData = @json_decode(trim($rawContent), true);
                if (is_array($jsonData) && !empty($jsonData['client_email']) && !empty($jsonData['private_key'])) {
                    $resolvedSource = 'fcm.local.php_as_json';
                    return $jsonData;
                }
            }

            // Case B: User copied markdown code fences into fcm.local.php
            $bt = chr(96);
            $bt3 = $bt . $bt . $bt;
            if ($rawContent && str_contains($rawContent, $bt3)) {
                // Strip markdown backtick code fences
                $cleaned = preg_replace('/^' . $bt3 . '[a-zA-Z0-9_-]*\s*/m', '', (string)$rawContent);
                $cleaned = preg_replace('/' . $bt3 . '\s*$/m', '', (string)$cleaned);
                $cleaned = trim((string)$cleaned);

                // If after stripping fences it is valid JSON
                if (str_starts_with($cleaned, '{')) {
                    $jsonData = @json_decode($cleaned, true);
                    if (is_array($jsonData) && !empty($jsonData['client_email']) && !empty($jsonData['private_key'])) {
                        $resolvedSource = 'fcm.local.php_json_sanitized';
                        return $jsonData;
                    }
                }
            }

            try {
                $localConfig = require $localFile;
                if (is_array($localConfig)) {
                    if (!empty($localConfig['client_email']) && !empty($localConfig['private_key'])) {
                        $resolvedSource = 'fcm.local.php';
                        return $localConfig;
                    }
                    if (!empty($localConfig['credentials_file']) && file_exists((string)$localConfig['credentials_file']) && is_readable((string)$localConfig['credentials_file'])) {
                        $raw = @file_get_contents((string)$localConfig['credentials_file']);
                        if ($raw) {
                            $parsed = json_decode($raw, true);
                            if (is_array($parsed) && !empty($parsed['client_email']) && !empty($parsed['private_key'])) {
                                $resolvedSource = 'fcm.local.php_custom_path';
                                return $parsed;
                            }
                        }
                    }
                }
            } catch (\Throwable $syntaxEx) {
                $errDetail = $syntaxEx->getMessage();
                self::$lastSendError = "Syntax error in backend/config/fcm.local.php: {$errDetail}. Please ensure no markdown code fences or backtick characters were pasted into fcm.local.php.";
                error_log("[Quizora FCM] " . self::$lastSendError);
            }
        }

        // 2. Credentials file stored outside the public web root (if host filesystem allows)
        $docRoot = $_SERVER['DOCUMENT_ROOT'] ?? '';
        if (!empty($docRoot)) {
            $outsidePaths = [
                dirname($docRoot) . '/secure/firebase_service_account.json',
                dirname($docRoot) . '/private/firebase_service_account.json',
                dirname($docRoot) . '/firebase_service_account.json'
            ];
            foreach ($outsidePaths as $path) {
                if (file_exists($path) && is_readable($path)) {
                    $raw = @file_get_contents($path);
                    if ($raw) {
                        $data = json_decode($raw, true);
                        if (is_array($data) && !empty($data['client_email']) && !empty($data['private_key'])) {
                            $resolvedSource = 'outside_web_root';
                            return $data;
                        }
                    }
                }
            }
        }

        // 3. Physical JSON credentials file inside backend/config/
        $filePath = self::getCredentialsPath();
        if (file_exists($filePath) && is_readable($filePath)) {
            $raw = @file_get_contents($filePath);
            if ($raw) {
                $data = json_decode($raw, true);
                if (is_array($data) && !empty($data['client_email']) && !empty($data['private_key'])) {
                    $resolvedSource = 'config_json_file';
                    return $data;
                }
            }
        }

        // 4. Fallback search in config directory
        $altPath = __DIR__ . '/../config/firebase_credentials.json';
        if (file_exists($altPath) && is_readable($altPath)) {
            $raw = @file_get_contents($altPath);
            if ($raw) {
                $data = json_decode($raw, true);
                if (is_array($data) && !empty($data['client_email']) && !empty($data['private_key'])) {
                    $resolvedSource = 'config_alt_json_file';
                    return $data;
                }
            }
        }

        // 5. Direct environment variable JSON payload (if supported by environment)
        $envJson = getenv('FIREBASE_SERVICE_ACCOUNT_JSON') ?: getenv('FCM_SERVICE_ACCOUNT_JSON');
        if (!empty($envJson)) {
            $data = json_decode((string)$envJson, true);
            if (is_array($data) && !empty($data['client_email']) && !empty($data['private_key'])) {
                $resolvedSource = 'environment_variable';
                return $data;
            }
        }

        return null;
    }

    /**
     * Sends a push notification to all active devices of a specific user.
     */
    public static function sendToUser(int $userId, string $title, string $message, array $data = []): int {
        return self::sendToUsers([$userId], $title, $message, $data);
    }

    /**
     * Sends push notifications to active devices of multiple users.
     */
    public static function sendToUsers(array $userIds, string $title, string $message, array $data = []): int {
        if (empty($userIds)) {
            return 0;
        }

        if (!self::isConfigured()) {
            $msg = "Service account credentials not found at: " . self::getCredentialsPath() . " or FIREBASE_SERVICE_ACCOUNT_JSON env. Push notifications skipped.";
            self::$lastSendError = $msg;
            error_log("[Quizora FCM] " . $msg);
            return 0;
        }

        $userIds = array_values(array_unique(array_filter(array_map('intval', $userIds), fn($id) => $id > 0)));
        if (empty($userIds)) {
            return 0;
        }

        $pdo = Database::getConnection();
        $inPlaceholders = implode(',', array_fill(0, count($userIds), '?'));

        $stmt = $pdo->prepare("
            SELECT id, user_id, fcm_token
            FROM user_device_tokens
            WHERE user_id IN ({$inPlaceholders})
              AND is_active = 1
        ");
        $stmt->execute($userIds);
        $tokens = $stmt->fetchAll(PDO::FETCH_ASSOC);

        if (empty($tokens)) {
            return 0;
        }

        $successCount = 0;
        foreach ($tokens as $tokenRecord) {
            $token = $tokenRecord['fcm_token'];
            $res = self::sendToToken($token, $title, $message, $data);
            if ($res) {
                $successCount++;
            }
        }

        return $successCount;
    }

    /**
     * Sends push notifications to all active institutional Administrators.
     */
    public static function sendToAdmins(string $title, string $message, array $data = []): int {
        $pdo = Database::getConnection();
        $stmt = $pdo->query("SELECT id FROM users WHERE role = 'ADMIN' AND status = 'ACTIVE'");
        $adminIds = $stmt->fetchAll(PDO::FETCH_COLUMN);

        if (empty($adminIds)) {
            return 0;
        }

        return self::sendToUsers($adminIds, $title, $message, $data);
    }

    /**
     * Dispatches push notification to all recipients mapped to a specific notification ID in user_notifications.
     */
    public static function sendToNotificationRecipients(
        int $notificationId,
        string $title,
        string $message,
        string $category = 'ANNOUNCEMENT',
        array $extraData = []
    ): int {
        if ($notificationId <= 0) return 0;

        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            SELECT DISTINCT un.user_id
            FROM user_notifications un
            JOIN users u ON u.id = un.user_id
            WHERE un.notification_id = :nid
              AND u.status = 'ACTIVE'
        ");
        $stmt->execute([':nid' => $notificationId]);
        $rows = $stmt->fetchAll(PDO::FETCH_COLUMN);

        if (empty($rows)) {
            return 0;
        }

        $data = array_merge([
            'category'        => $category,
            'notification_id' => (string)$notificationId,
            'target_screen'   => 'announcements'
        ], $extraData);

        return self::sendToUsers($rows, $title, $message, $data);
    }

    /**
     * Dispatches push notification to active students assigned to a test.
     */
    public static function sendToTestAssignedStudents(int $testId, string $title, string $message, array $extraData = []): int {
        if ($testId <= 0) return 0;

        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            SELECT DISTINCT ta.student_id
            FROM test_assignments ta
            JOIN users u ON u.id = ta.student_id
            WHERE ta.test_id = :tid
              AND u.status = 'ACTIVE'
        ");
        $stmt->execute([':tid' => $testId]);
        $studentIds = $stmt->fetchAll(PDO::FETCH_COLUMN);

        if (empty($studentIds)) {
            return 0;
        }

        $data = array_merge([
            'category'      => 'TEST',
            'test_id'       => (string)$testId,
            'target_screen' => 'test_details'
        ], $extraData);

        return self::sendToUsers($studentIds, $title, $message, $data);
    }

    /**
     * Dispatches push notification to active students who attempted a test when results are published.
     */
    public static function sendToTestAttemptStudents(int $testId, string $title, string $message, array $extraData = []): int {
        if ($testId <= 0) return 0;

        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            SELECT DISTINCT ta.student_id
            FROM test_attempts ta
            JOIN users u ON u.id = ta.student_id
            WHERE ta.test_id = :tid
              AND u.status = 'ACTIVE'
        ");
        $stmt->execute([':tid' => $testId]);
        $studentIds = $stmt->fetchAll(PDO::FETCH_COLUMN);

        if (empty($studentIds)) {
            return 0;
        }

        $data = array_merge([
            'category'      => 'RESULT',
            'test_id'       => (string)$testId,
            'target_screen' => 'test_result'
        ], $extraData);

        return self::sendToUsers($studentIds, $title, $message, $data);
    }

    /**
     * Sends an individual FCM message to a single device token using HTTP v1.
     */
    public static function sendToToken(string $token, string $title, string $message, array $data = []): bool {
        if (empty($token)) {
            self::$lastSendError = "Empty target token provided";
            return false;
        }

        $accessToken = self::getOAuthAccessToken();
        if (empty($accessToken)) {
            return false;
        }

        $projectId = self::getProjectId();
        $url = "https://fcm.googleapis.com/v1/projects/{$projectId}/messages:send";

        // Convert all data dictionary values to string (required by FCM HTTP v1)
        $stringData = [];
        $stringData['title'] = (string)$title;
        $stringData['message'] = (string)$message;
        foreach ($data as $k => $v) {
            $stringData[(string)$k] = is_scalar($v) ? (string)$v : json_encode($v);
        }

        $category = isset($data['category']) ? (string)$data['category'] : 'SYSTEM';
        $targetScreen = isset($data['target_screen']) ? (string)$data['target_screen'] : '';

        // Select accurate channel according to Android channel definitions
        $channelId = 'quizora_general_notifications';
        if ('TEST' === $category || 'RESULT' === $category || 'test_details' === $targetScreen || 'test_result' === $targetScreen) {
            $channelId = 'quizora_academic_alerts';
        } elseif ('SUPPORT' === $category || 'complaint_details' === $targetScreen || 'admin_complaint_details' === $targetScreen) {
            $channelId = 'quizora_support_channel';
        }

        $payload = [
            'message' => [
                'token' => $token,
                'notification' => [
                    'title' => $title,
                    'body'  => $message
                ],
                'data' => $stringData,
                'android' => [
                    'priority' => 'HIGH',
                    'notification' => [
                        'channel_id' => $channelId,
                        'icon'       => 'ic_notification',
                        'color'      => '#1E3A8A',
                        'sound'      => 'default'
                    ]
                ]
            ]
        ];

        $jsonPayload = json_encode($payload);

        $ch = curl_init();
        curl_setopt($ch, CURLOPT_URL, $url);
        curl_setopt($ch, CURLOPT_POST, true);
        curl_setopt($ch, CURLOPT_POSTFIELDS, $jsonPayload);
        curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
        curl_setopt($ch, CURLOPT_HTTPHEADER, [
            'Authorization: Bearer ' . $accessToken,
            'Content-Type: application/json; UTF-8'
        ]);
        curl_setopt($ch, CURLOPT_TIMEOUT, 12);
        curl_setopt($ch, CURLOPT_CONNECTTIMEOUT, 6);

        $response = curl_exec($ch);
        $httpCode = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
        $curlError = curl_error($ch);
        curl_close($ch);

        if ($curlError) {
            self::$lastSendError = "cURL transport error: " . $curlError;
            error_log("[Quizora FCM] " . self::$lastSendError);
            return false;
        }

        if ($httpCode === 200) {
            self::$lastSendError = null;
            return true;
        }

        // Handle unregistered or invalid tokens (e.g. app uninstalled or token expired)
        if ($httpCode === 404 || str_contains((string)$response, 'UNREGISTERED') || str_contains((string)$response, 'NOT_FOUND')) {
            self::deactivateToken($token);
            self::$lastSendError = "Token unregistered by Firebase; marked inactive in database.";
            error_log("[Quizora FCM] " . self::$lastSendError);
            return false;
        }

        self::$lastSendError = "FCM v1 returned HTTP {$httpCode}: {$response}";
        error_log("[Quizora FCM] " . self::$lastSendError);
        return false;
    }

    /**
     * Marks a token inactive in the database.
     */
    private static function deactivateToken(string $token): void {
        try {
            $pdo = Database::getConnection();
            $stmt = $pdo->prepare("UPDATE user_device_tokens SET is_active = 0, last_seen_at = NOW() WHERE fcm_token = :token");
            $stmt->execute([':token' => $token]);
        } catch (Throwable $e) {
            error_log("[Quizora FCM] Failed to mark token inactive: " . $e->getMessage());
        }
    }

    /**
     * Obtains an OAuth 2.0 access token using standard Google Service Account RS256 JWT flow.
     */
    private static function getOAuthAccessToken(): ?string {
        $now = time();
        if (self::$cachedAccessToken !== null && ($self::$cachedTokenExpiresAt - 60) > $now) {
            return self::$cachedAccessToken;
        }

        // Check local disk cache in temp directory
        $cacheFile = sys_get_temp_dir() . '/quizora_fcm_oauth_' . md5(self::getProjectId()) . '.json';
        if (file_exists($cacheFile)) {
            $cacheContent = @file_get_contents($cacheFile);
            if ($cacheContent) {
                $cacheData = json_decode($cacheContent, true);
                if (is_array($cacheData) && !empty($cacheData['token']) && ($cacheData['expires_at'] - 60) > $now) {
                    self::$cachedAccessToken = $cacheData['token'];
                    self::$cachedTokenExpiresAt = (int)$cacheData['expires_at'];
                    return self::$cachedAccessToken;
                }
            }
        }

        $creds = self::getCredentialsData();
        if (!$creds) {
            self::$lastSendError = "Service account credentials could not be loaded";
            return null;
        }

        $header = ['alg' => 'RS256', 'typ' => 'JWT'];
        $claims = [
            'iss'   => $creds['client_email'],
            'scope' => 'https://www.googleapis.com/auth/firebase.messaging',
            'aud'   => 'https://oauth2.googleapis.com/token',
            'exp'   => $now + 3600,
            'iat'   => $now
        ];

        $encodedHeader = self::base64UrlEncode(json_encode($header));
        $encodedClaims = self::base64UrlEncode(json_encode($claims));
        $signingInput  = $encodedHeader . '.' . $encodedClaims;

        // Normalize private key string (restore newlines if escaped in environment variables)
        $rawKey = (string)$creds['private_key'];
        if (str_contains($rawKey, '\n')) {
            $rawKey = str_replace('\n', "\n", $rawKey);
        }

        $privateKey = openssl_pkey_get_private($rawKey);
        if (!$privateKey) {
            self::$lastSendError = "OpenSSL unable to parse private key from service account";
            error_log("[Quizora FCM] " . self::$lastSendError);
            return null;
        }

        $signature = '';
        if (!openssl_sign($signingInput, $signature, $privateKey, OPENSSL_ALGO_SHA256)) {
            self::$lastSendError = "OpenSSL failed to sign JWT assertion with private key";
            error_log("[Quizora FCM] " . self::$lastSendError);
            return null;
        }

        $jwt = $signingInput . '.' . self::base64UrlEncode($signature);

        // Exchange JWT with Google OAuth 2.0 token endpoint
        $ch = curl_init();
        curl_setopt($ch, CURLOPT_URL, 'https://oauth2.googleapis.com/token');
        curl_setopt($ch, CURLOPT_POST, true);
        curl_setopt($ch, CURLOPT_POSTFIELDS, http_build_query([
            'grant_type' => 'urn:ietf:params:oauth:grant-type:jwt-bearer',
            'assertion'  => $jwt
        ]));
        curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
        curl_setopt($ch, CURLOPT_HTTPHEADER, ['Content-Type: application/x-www-form-urlencoded']);
        curl_setopt($ch, CURLOPT_TIMEOUT, 10);
        curl_setopt($ch, CURLOPT_CONNECTTIMEOUT, 5);

        $authResponse = curl_exec($ch);
        $authCode = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
        $curlError = curl_error($ch);
        curl_close($ch);

        if ($curlError) {
            self::$lastSendError = "Google OAuth cURL error: " . $curlError;
            error_log("[Quizora FCM] " . self::$lastSendError);
            return null;
        }

        if ($authCode !== 200 || !$authResponse) {
            self::$lastSendError = "OAuth token exchange failed with HTTP {$authCode}: {$authResponse}";
            error_log("[Quizora FCM] " . self::$lastSendError);
            return null;
        }

        $tokenData = json_decode((string)$authResponse, true);
        if (!is_array($tokenData) || empty($tokenData['access_token'])) {
            self::$lastSendError = "Access token missing from Google OAuth response";
            error_log("[Quizora FCM] " . self::$lastSendError);
            return null;
        }

        $accessToken = (string)$tokenData['access_token'];
        $expiresIn = isset($tokenData['expires_in']) ? (int)$tokenData['expires_in'] : 3600;
        $expiresAt = $now + $expiresIn;

        self::$cachedAccessToken = $accessToken;
        self::$cachedTokenExpiresAt = $expiresAt;

        @file_put_contents($cacheFile, json_encode([
            'token'      => $accessToken,
            'expires_at' => $expiresAt
        ]));

        return $accessToken;
    }

    /**
     * Determines the active Firebase Project ID.
     */
    public static function getProjectId(): string {
        $creds = self::getCredentialsData();
        if ($creds && !empty($creds['project_id'])) {
            return (string)$creds['project_id'];
        }
        if (defined('FCM_PROJECT_ID') && !empty(FCM_PROJECT_ID)) {
            return (string)FCM_PROJECT_ID;
        }
        return 'quizora-e0c94';
    }

    /**
     * Retrieves the last recorded error message for diagnostics.
     */
    public static function getLastError(): ?string {
        return self::$lastSendError;
    }

    /**
     * Sends push notifications to a user and returns a detailed status array.
     * Prevents TypeError on scalar access in diagnostic endpoints.
     */
    public static function sendToUserDetailed(int $userId, string $title, string $message, array $data = []): array {
        if (!self::isConfigured()) {
            return [
                'success'    => false,
                'sent_count' => 0,
                'error'      => 'Firebase service account credentials are not configured.',
                'last_error' => self::$lastSendError
            ];
        }

        if ($userId <= 0) {
            return [
                'success'    => false,
                'sent_count' => 0,
                'error'      => 'Invalid user ID provided.',
                'last_error' => null
            ];
        }

        $tokens = [];
        try {
            $pdo = Database::getConnection();
            $stmt = $pdo->prepare("SELECT id, user_id, fcm_token FROM user_device_tokens WHERE user_id = :uid AND is_active = 1");
            $stmt->execute([':uid' => $userId]);
            $tokens = $stmt->fetchAll(PDO::FETCH_ASSOC);
        } catch (Throwable $e) {
            error_log("[Quizora FCM] Failed to query user tokens: " . $e->getMessage());
            return [
                'success'    => false,
                'sent_count' => 0,
                'error'      => 'Database error querying device tokens: ' . $e->getMessage(),
                'last_error' => $e->getMessage()
            ];
        }

        if (empty($tokens)) {
            return [
                'success'    => false,
                'sent_count' => 0,
                'error'      => 'No active device tokens found for your account. Please open the Quizora mobile app to register your device.',
                'last_error' => null
            ];
        }

        $sentCount = 0;
        $failedCount = 0;
        $lastErr = null;

        foreach ($tokens as $tokenRow) {
            $token = (string)$tokenRow['fcm_token'];
            $ok = self::sendToToken($token, $title, $message, $data);
            if ($ok) {
                $sentCount++;
            } else {
                $failedCount++;
                $lastErr = self::$lastSendError;
            }
        }

        return [
            'success'      => ($sentCount > 0),
            'sent_count'   => $sentCount,
            'failed_count' => $failedCount,
            'error'        => ($sentCount === 0) ? ($lastErr ?? 'Failed to send to any registered device') : null,
            'last_error'   => $lastErr
        ];
    }

    /**
     * Validates credential loading separately from network connectivity.
     * Checks if fcm.local.php or JSON was loaded, verifies project ID, client email,
     * and confirms OpenSSL can parse the RS256 private key without exposing secrets.
     */
    public static function testCredentials(): array {
        $source = 'none';
        $creds = self::getCredentialsData($source);

        if (!$creds) {
            $msg = self::$lastSendError ?: 'No credentials found. Ensure fcm.local.php or firebase_service_account.json is in backend/config/';
            return [
                'configured'     => false,
                'source'         => 'none',
                'project_id'     => null,
                'client_email'   => null,
                'valid_key'      => false,
                'error'          => self::$lastSendError,
                'message'        => $msg
            ];
        }

        $projectId = (string)($creds['project_id'] ?? '');
        $clientEmail = (string)($creds['client_email'] ?? '');
        $rawKey = (string)($creds['private_key'] ?? '');

        if (str_contains($rawKey, '\n')) {
            $rawKey = str_replace('\n', "\n", $rawKey);
        }

        $validKey = false;
        $keyError = null;

        if (function_exists('openssl_pkey_get_private')) {
            $res = openssl_pkey_get_private($rawKey);
            if ($res !== false) {
                $validKey = true;
            } else {
                $keyError = "OpenSSL failed to parse private key. Verify PEM format and line endings.";
            }
        } else {
            $keyError = "PHP OpenSSL extension is not installed.";
        }

        return [
            'configured'     => $validKey,
            'source'         => $source,
            'project_id'     => !empty($projectId) ? $projectId : 'quizora-e0c94',
            'client_email'   => !empty($clientEmail) ? $clientEmail : 'Unknown',
            'valid_key'      => $validKey,
            'key_type'       => $validKey ? 'RS256 Private Key verified' : 'Invalid',
            'error'          => $keyError,
            'message'        => $validKey 
                ? 'Credentials and RS256 private key loaded and validated successfully.' 
                : ($keyError ?? 'Invalid credentials structure.')
        ];
    }

    /**
     * Tests outbound HTTPS connectivity to both Google OAuth2 and FCM endpoints.
     * Crucial for diagnosing hosting firewalls and outbound connection blocks (e.g. InfinityFree free tier).
     */
    public static function testOutboundConnectivity(): array {
        if (!function_exists('curl_init')) {
            return [
                'success'        => false,
                'curl_available' => false,
                'error'          => 'PHP cURL extension is not enabled on this server.',
                'summary'        => 'PHP cURL extension missing.'
            ];
        }

        $probe = function(string $url): array {
            $ch = curl_init();
            curl_setopt($ch, CURLOPT_URL, $url);
            curl_setopt($ch, CURLOPT_NOBODY, true); // HEAD request only
            curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
            curl_setopt($ch, CURLOPT_TIMEOUT, 6);
            curl_setopt($ch, CURLOPT_CONNECTTIMEOUT, 4);
            curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, true);
            curl_setopt($ch, CURLOPT_USERAGENT, 'Quizora-FCM-Diagnostic/2.0');

            $result = curl_exec($ch);
            $httpCode = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
            $curlError = curl_error($ch);
            $curlErrno = curl_errno($ch);
            curl_close($ch);

            if ($curlError) {
                return [
                    'reachable'  => false,
                    'errno'      => $curlErrno,
                    'error'      => $curlError,
                    'is_blocked' => true
                ];
            }

            return [
                'reachable'  => true,
                'http_code'  => $httpCode,
                'is_blocked' => false
            ];
        };

        $oauth = $probe('https://oauth2.googleapis.com');
        $fcm = $probe('https://fcm.googleapis.com');

        $overallSuccess = ($oauth['reachable'] && $fcm['reachable']);

        return [
            'success'                => $overallSuccess,
            'curl_available'         => true,
            'oauth2_google_endpoint' => $oauth,
            'fcm_google_endpoint'    => $fcm,
            'summary'                => $overallSuccess
                ? 'Outbound HTTPS connectivity to Google APIs is available.'
                : 'Outbound HTTPS connection to Google APIs failed. Hosting firewall may be blocking port 443 outbound.'
        ];
    }

    /**
     * Returns complete server-side diagnostic information without exposing private keys.
     */
    public static function getDiagnostics(): array {
        $credTest = self::testCredentials();
        $connTest = self::testOutboundConnectivity();

        $activeTokens = 0;
        try {
            $pdo = Database::getConnection();
            $stmt = $pdo->query("SELECT COUNT(*) FROM user_device_tokens WHERE is_active = 1");
            $activeTokens = (int)$stmt->fetchColumn();
        } catch (Throwable $ignored) {}

        return [
            'is_configured'         => $credTest['configured'],
            'configured'            => $credTest['configured'],
            'source'                => $credTest['source'],
            'project_id'            => $credTest['project_id'],
            'client_email'          => $credTest['client_email'],
            'credentials_test'      => $credTest,
            'credentials_path'      => self::getCredentialsPath(),
            'credentials_exists'    => file_exists(self::getCredentialsPath()),
            'openssl_installed'     => function_exists('openssl_sign'),
            'curl_installed'        => function_exists('curl_init'),
            'active_tokens'         => $activeTokens,
            'outbound_connectivity' => $connTest,
            'last_error'            => self::$lastSendError
        ];
    }

    /**
     * URL-safe Base64 encoding.
     */
    private static function base64UrlEncode(string $data): string {
        return rtrim(strtr(base64_encode($data), '+/', '-_'), '=');
    }
}
