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

    /**
     * Checks if Firebase service account credentials file is present and readable.
     */
    public static function isConfigured(): bool {
        $path = self::getCredentialsPath();
        return !empty($path) && file_exists($path) && is_readable($path);
    }

    /**
     * Retrieves the configured service account credentials file path.
     */
    public static function getCredentialsPath(): string {
        if (defined('FCM_CREDENTIALS_FILE') && !empty(FCM_CREDENTIALS_FILE)) {
            return FCM_CREDENTIALS_FILE;
        }
        return __DIR__ . '/../config/firebase_service_account.json';
    }

    /**
     * Sends a push notification to all active devices of a specific user.
     *
     * @param int $userId Target user ID
     * @param string $title Notification title
     * @param string $message Notification body text
     * @param array $data Contextual payload for client routing
     * @return int Number of successfully delivered push dispatches
     */
    public static function sendToUser(int $userId, string $title, string $message, array $data = []): int {
        return self::sendToUsers([$userId], $title, $message, $data);
    }

    /**
     * Sends push notifications to active devices of multiple users.
     *
     * @param array $userIds List of user IDs
     * @param string $title Notification title
     * @param string $message Notification body text
     * @param array $data Contextual payload for client routing
     * @return int Number of successful deliveries
     */
    public static function sendToUsers(array $userIds, string $title, string $message, array $data = []): int {
        if (empty($userIds)) {
            return 0;
        }

        if (!self::isConfigured()) {
            error_log("[Quizora FCM] Service account credentials not found at: " . self::getCredentialsPath() . ". Push notification skipped.");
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
            SELECT DISTINCT user_id
            FROM user_notifications
            WHERE notification_id = :nid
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
     * Dispatches push notification to students assigned to a test.
     */
    public static function sendToTestAssignedStudents(int $testId, string $title, string $message, array $extraData = []): int {
        if ($testId <= 0) return 0;

        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            SELECT DISTINCT student_id
            FROM test_assignments
            WHERE test_id = :tid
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
     * Dispatches push notification to students who attempted a test when results are published.
     */
    public static function sendToTestAttemptStudents(int $testId, string $title, string $message, array $extraData = []): int {
        if ($testId <= 0) return 0;

        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            SELECT DISTINCT student_id
            FROM test_attempts
            WHERE test_id = :tid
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
        if (empty($token)) return false;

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
                        'channel_id' => 'quizora_general_notifications',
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
        curl_setopt($ch, CURLOPT_TIMEOUT, 10);

        $response = curl_exec($ch);
        $httpCode = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
        $curlError = curl_error($ch);
        curl_close($ch);

        if ($curlError) {
            error_log("[Quizora FCM] cURL transport error: " . $curlError);
            return false;
        }

        if ($httpCode === 200) {
            return true;
        }

        // Handle unregistered or invalid tokens (e.g. app uninstalled or token expired)
        if ($httpCode === 404 || str_contains((string)$response, 'UNREGISTERED') || str_contains((string)$response, 'NOT_FOUND')) {
            self::deactivateToken($token);
            error_log("[Quizora FCM] Token unregistered by Firebase, marked inactive.");
            return false;
        }

        error_log("[Quizora FCM] Message send failed with HTTP {$httpCode}: {$response}");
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

        $credsPath = self::getCredentialsPath();
        if (!file_exists($credsPath)) {
            return null;
        }

        $rawCreds = file_get_contents($credsPath);
        if (!$rawCreds) return null;

        $creds = json_decode($rawCreds, true);
        if (!is_array($creds) || empty($creds['client_email']) || empty($creds['private_key'])) {
            error_log("[Quizora FCM] Invalid service account JSON structure.");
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

        $privateKey = openssl_pkey_get_private($creds['private_key']);
        if (!$privateKey) {
            error_log("[Quizora FCM] Unable to parse private key from service account credentials.");
            return null;
        }

        $signature = '';
        if (!openssl_sign($signingInput, $signature, $privateKey, OPENSSL_ALGO_SHA256)) {
            error_log("[Quizora FCM] OpenSSL failed to sign JWT assertion.");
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

        $authResponse = curl_exec($ch);
        $authCode = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if ($authCode !== 200 || !$authResponse) {
            error_log("[Quizora FCM] OAuth token exchange failed with HTTP {$authCode}: {$authResponse}");
            return null;
        }

        $tokenData = json_decode($authResponse, true);
        if (!is_array($tokenData) || empty($tokenData['access_token'])) {
            error_log("[Quizora FCM] Access token missing from Google OAuth response.");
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
    private static function getProjectId(): string {
        if (defined('FCM_PROJECT_ID') && !empty(FCM_PROJECT_ID)) {
            return FCM_PROJECT_ID;
        }
        $credsPath = self::getCredentialsPath();
        if (file_exists($credsPath)) {
            $raw = @file_get_contents($credsPath);
            if ($raw) {
                $data = json_decode($raw, true);
                if (!empty($data['project_id'])) {
                    return (string)$data['project_id'];
                }
            }
        }
        return 'quizora-e0c94';
    }

    /**
     * URL-safe Base64 encoding.
     */
    private static function base64UrlEncode(string $data): string {
        return rtrim(strtr(base64_encode($data), '+/', '-_'), '=');
    }
}
