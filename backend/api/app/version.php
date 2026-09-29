<?php
/**
 * App Version & Update Enforcement API
 * GET /api/app/version.php?platform=ANDROID
 */

declare(strict_types=1);

require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$platform = isset($_GET['platform']) ? strtoupper(trim((string)$_GET['platform'])) : 'ANDROID';

$pdo = Database::getConnection();
$stmt = $pdo->prepare("
    SELECT platform, current_version, minimum_supported_version,
           is_force_update_required, update_url, release_notes
    FROM app_versions
    WHERE platform = :platform
    LIMIT 1
");
$stmt->execute([':platform' => $platform]);
$version = $stmt->fetch();

if (!$version) {
    // Default safe fallback if database unseeded
    $version = [
        'platform'                  => 'ANDROID',
        'current_version'           => '2.0.0',
        'minimum_supported_version' => '2.0.0',
        'is_force_update_required'  => false,
        'update_url'                => 'https://play.google.com/store/apps/details?id=com.quizora.app',
        'release_notes'             => 'Quizora Native 2.0 release'
    ];
} else {
    $version['is_force_update_required'] = (bool)$version['is_force_update_required'];
}

Response::success("Version info retrieved", ['version' => $version]);
