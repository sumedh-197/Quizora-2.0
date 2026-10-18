<?php
/**
 * api/admin/help/articles.php
 * Administrator management of troubleshooting articles, translations, steps, and keywords
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../helpers/chatbot_engine.php';
require_once __DIR__ . '/../../../config/database.php';

Response::init();

$currentAdmin = RoleMiddleware::requireAdmin();

$method = $_SERVER['REQUEST_METHOD'];

// 1. GET: List all articles with multilingual translations
if ($method === 'GET') {
    $pdo = Database::getConnection();
    
    // Check if database table has articles
    $stmt = $pdo->query("
        SELECT a.id, a.category_key, a.problem_key, a.display_order, a.is_published, a.screenshot_path, a.updated_at,
               t.language_code, t.title, t.summary, t.steps_json, t.aliases_json
        FROM help_articles a
        LEFT JOIN help_article_translations t ON t.article_id = a.id
        ORDER BY a.category_key, a.display_order ASC
    ");
    $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);

    $articles = [];
    if (!empty($rows)) {
        foreach ($rows as $r) {
            $key = $r['problem_key'];
            if (!isset($articles[$key])) {
                $articles[$key] = [
                    'id' => (int)$r['id'],
                    'category_key' => $r['category_key'],
                    'problem_key' => $r['problem_key'],
                    'display_order' => (int)$r['display_order'],
                    'is_published' => (bool)$r['is_published'],
                    'screenshot_path' => $r['screenshot_path'],
                    'updated_at' => $r['updated_at'],
                    'translations' => []
                ];
            }
            if (!empty($r['language_code'])) {
                $articles[$key]['translations'][$r['language_code']] = [
                    'title' => $r['title'],
                    'summary' => $r['summary'],
                    'steps' => json_decode($r['steps_json'] ?? '[]', true) ?: [],
                    'aliases' => json_decode($r['aliases_json'] ?? '[]', true) ?: []
                ];
            }
        }
        $articles = array_values($articles);
    } else {
        // Fallback to static catalog from ChatbotEngine so admin has complete initial content
        $catalog = ChatbotEngine::getProblemCatalog();
        $idx = 1;
        foreach ($catalog as $key => $item) {
            $articles[] = [
                'id' => $idx++,
                'category_key' => $item['category'],
                'problem_key' => $key,
                'display_order' => $idx * 10,
                'is_published' => true,
                'screenshot_path' => null,
                'updated_at' => date('Y-m-d H:i:s'),
                'translations' => [
                    'en' => [
                        'title' => $item['title']['en'],
                        'summary' => $item['summary']['en'],
                        'steps' => $item['steps']['en'],
                        'aliases' => $item['aliases']
                    ],
                    'hi' => [
                        'title' => $item['title']['hi'] ?? '',
                        'summary' => $item['summary']['hi'] ?? '',
                        'steps' => $item['steps']['hi'] ?? [],
                        'aliases' => []
                    ],
                    'mr' => [
                        'title' => $item['title']['mr'] ?? '',
                        'summary' => $item['summary']['mr'] ?? '',
                        'steps' => $item['steps']['mr'] ?? [],
                        'aliases' => []
                    ]
                ]
            ];
        }
    }

    Response::success("Help articles retrieved successfully", [
        'articles' => $articles
    ]);
}

// 2. POST: Create or Update an Article
if ($method === 'POST') {
    $input = Response::getJsonInput();
    Validator::requireFields($input, ['problem_key', 'category_key']);

    $problemKey = trim((string)$input['problem_key']);
    $categoryKey = trim((string)$input['category_key']);
    $displayOrder = isset($input['display_order']) ? (int)$input['display_order'] : 0;
    $isPublished = isset($input['is_published']) ? ((bool)$input['is_published'] ? 1 : 0) : 1;
    $screenshotPath = !empty($input['screenshot_path']) ? trim((string)$input['screenshot_path']) : null;
    $translations = isset($input['translations']) && is_array($input['translations']) ? $input['translations'] : [];

    $pdo = Database::getConnection();

    try {
        $pdo->beginTransaction();

        // Upsert master article row
        $stmt = $pdo->prepare("
            INSERT INTO help_articles (category_key, problem_key, display_order, is_published, screenshot_path, updated_at)
            VALUES (:category_key, :problem_key, :display_order, :is_published, :screenshot_path, NOW())
            ON DUPLICATE KEY UPDATE
                category_key = VALUES(category_key),
                display_order = VALUES(display_order),
                is_published = VALUES(is_published),
                screenshot_path = VALUES(screenshot_path),
                updated_at = NOW()
        ");
        $stmt->execute([
            ':category_key' => $categoryKey,
            ':problem_key' => $problemKey,
            ':display_order' => $displayOrder,
            ':is_published' => $isPublished,
            ':screenshot_path' => $screenshotPath
        ]);

        // Get article ID
        $idStmt = $pdo->prepare("SELECT id FROM help_articles WHERE problem_key = :pk LIMIT 1");
        $idStmt->execute([':pk' => $problemKey]);
        $articleId = (int)$idStmt->fetchColumn();

        // Upsert translations (EN, HI, MR)
        foreach (['en', 'hi', 'mr'] as $langCode) {
            if (isset($translations[$langCode]) && is_array($translations[$langCode])) {
                $t = $translations[$langCode];
                $title = trim((string)($t['title'] ?? ''));
                $summary = trim((string)($t['summary'] ?? ''));
                $stepsJson = json_encode($t['steps'] ?? []);
                $aliasesJson = json_encode($t['aliases'] ?? []);

                if (!empty($title)) {
                    $tStmt = $pdo->prepare("
                        INSERT INTO help_article_translations
                        (article_id, language_code, title, summary, steps_json, aliases_json)
                        VALUES
                        (:art_id, :lang, :title, :summary, :steps, :aliases)
                        ON DUPLICATE KEY UPDATE
                            title = VALUES(title),
                            summary = VALUES(summary),
                            steps_json = VALUES(steps_json),
                            aliases_json = VALUES(aliases_json)
                    ");
                    $tStmt->execute([
                        ':art_id' => $articleId,
                        ':lang' => $langCode,
                        ':title' => $title,
                        ':summary' => $summary,
                        ':steps' => $stepsJson,
                        ':aliases' => $aliasesJson
                    ]);
                }
            }
        }

        $pdo->commit();

        Response::success("Help article saved successfully", [
            'article_id' => $articleId,
            'problem_key' => $problemKey,
            'is_published' => (bool)$isPublished
        ]);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) {
            $pdo->rollBack();
        }
        Response::error("Failed to save article: " . $e->getMessage(), "DB_ERROR", 500);
    }
}

Response::error("Method not allowed", "METHOD_NOT_ALLOWED", 405);
