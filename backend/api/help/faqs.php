<?php
/**
 * GET api/help/faqs.php
 * Retrieve localized FAQs and support categories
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

// Student authentication required
$currentUser = AuthMiddleware::authenticate();

$lang = isset($_GET['lang']) ? trim((string)$_GET['lang']) : ChatbotEngine::LANG_EN;
if (!in_array($lang, [ChatbotEngine::LANG_EN, ChatbotEngine::LANG_HI, ChatbotEngine::LANG_MR], true)) {
    $lang = ChatbotEngine::LANG_EN;
}

$rawFaqs = ChatbotEngine::getFaqs($lang);
$formattedFaqs = [];
foreach ($rawFaqs as $faq) {
    $formattedFaqs[] = [
        'id' => $faq['id'],
        'question' => $faq['question'][$lang] ?? $faq['question']['en'],
        'answer' => $faq['answer'][$lang] ?? $faq['answer']['en']
    ];
}

$categories = ChatbotEngine::getCategories($lang);

Response::success("Help FAQs retrieved successfully", [
    'language' => $lang,
    'categories' => $categories,
    'faqs' => $formattedFaqs
]);
