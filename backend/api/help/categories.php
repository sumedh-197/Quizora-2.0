<?php
/**
 * GET api/help/categories.php
 * Retrieve support categories and topics
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/chatbot_engine.php';

Response::init();

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$currentUser = AuthMiddleware::authenticate();

$lang = isset($_GET['lang']) ? trim((string)$_GET['lang']) : ChatbotEngine::LANG_EN;
if (!in_array($lang, [ChatbotEngine::LANG_EN, ChatbotEngine::LANG_HI, ChatbotEngine::LANG_MR], true)) {
    $lang = ChatbotEngine::LANG_EN;
}

$categories = ChatbotEngine::getCategories($lang);
$catalog = ChatbotEngine::getProblemCatalog();

$topics = [];
foreach ($catalog as $key => $prob) {
    $topics[] = [
        'key' => $key,
        'category_key' => $prob['category'],
        'title' => $prob['title'][$lang] ?? $prob['title']['en'],
        'summary' => $prob['summary'][$lang] ?? $prob['summary']['en']
    ];
}

Response::success("Support categories retrieved successfully", [
    'language' => $lang,
    'categories' => $categories,
    'topics' => $topics
]);
