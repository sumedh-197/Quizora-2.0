<?php
/**
 * api/admin/help/faqs.php
 * Administrator management of Help & Support FAQs and translations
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

// 1. GET: List FAQs with translations and audience distinction
if ($method === 'GET') {
    $pdo = Database::getConnection();

    $requestedAudience = isset($_GET['audience']) ? strtoupper(trim((string)$_GET['audience'])) : 'ALL';

    // Safe detection if audience column exists
    $hasAudienceCol = false;
    try {
        $colCheck = $pdo->query("SHOW COLUMNS FROM help_faqs LIKE 'audience'");
        if ($colCheck && $colCheck->fetch()) {
            $hasAudienceCol = true;
        }
    } catch (Throwable $t) {
        $hasAudienceCol = false;
    }

    $audienceSelect = $hasAudienceCol ? ", f.audience" : "";
    $stmt = $pdo->query("
        SELECT f.id, f.category_key, f.display_order, f.is_published, f.created_at {$audienceSelect},
               t.language_code, t.question, t.answer
        FROM help_faqs f
        LEFT JOIN help_faq_translations t ON t.faq_id = f.id
        ORDER BY f.display_order ASC, f.id ASC
    ");
    $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);

    $faqs = [];
    if (!empty($rows)) {
        foreach ($rows as $r) {
            $id = (int)$r['id'];
            $aud = 'STUDENT';
            if ($hasAudienceCol && !empty($r['audience'])) {
                $aud = strtoupper(trim((string)$r['audience']));
            } elseif (strtolower($r['category_key']) === 'admin' || strpos(strtolower($r['category_key']), 'admin') === 0) {
                $aud = 'ADMIN';
            }

            if (!isset($faqs[$id])) {
                $faqs[$id] = [
                    'id' => $id,
                    'category_key' => $r['category_key'],
                    'audience' => $aud,
                    'display_order' => (int)$r['display_order'],
                    'is_published' => (bool)$r['is_published'],
                    'created_at' => $r['created_at'],
                    'translations' => []
                ];
            }
            if (!empty($r['language_code'])) {
                $faqs[$id]['translations'][$r['language_code']] = [
                    'question' => $r['question'],
                    'answer' => $r['answer']
                ];
            }
        }
        $faqs = array_values($faqs);
    } else {
        // Fallback to static catalog from ChatbotEngine (strictly student-facing FAQs)
        $staticFaqs = ChatbotEngine::getFaqs('en');
        foreach ($staticFaqs as $sf) {
            $faqs[] = [
                'id' => (int)$sf['id'],
                'category_key' => 'general',
                'audience' => 'STUDENT',
                'display_order' => (int)$sf['id'] * 10,
                'is_published' => true,
                'created_at' => date('Y-m-d H:i:s'),
                'translations' => [
                    'en' => [
                        'question' => $sf['question']['en'] ?? '',
                        'answer' => $sf['answer']['en'] ?? ''
                    ],
                    'hi' => [
                        'question' => $sf['question']['hi'] ?? '',
                        'answer' => $sf['answer']['hi'] ?? ''
                    ],
                    'mr' => [
                        'question' => $sf['question']['mr'] ?? '',
                        'answer' => $sf['answer']['mr'] ?? ''
                    ]
                ]
            ];
        }
    }

    // Filter by requested audience if specified
    if ($requestedAudience !== 'ALL') {
        $faqs = array_values(array_filter($faqs, function($f) use ($requestedAudience) {
            return ($f['audience'] ?? 'STUDENT') === $requestedAudience;
        }));
    }

    Response::success("FAQs retrieved successfully", [
        'faqs' => $faqs
    ]);
}

// 2. POST: Create or Update FAQ
if ($method === 'POST') {
    $input = Response::getJsonInput();

    // Check if delete action
    if (isset($input['action']) && strtoupper(trim((string)$input['action'])) === 'DELETE') {
        Validator::requireFields($input, ['faq_id']);
        $faqId = (int)$input['faq_id'];
        $pdo = Database::getConnection();
        $delStmt = $pdo->prepare("DELETE FROM help_faqs WHERE id = :id");
        $delStmt->execute([':id' => $faqId]);
        Response::success("FAQ deleted successfully", ['faq_id' => $faqId]);
    }

    $faqId = isset($input['faq_id']) ? (int)$input['faq_id'] : 0;
    $categoryKey = isset($input['category_key']) ? trim((string)$input['category_key']) : 'general';
    $displayOrder = isset($input['display_order']) ? (int)$input['display_order'] : 0;
    $isPublished = isset($input['is_published']) ? ((bool)$input['is_published'] ? 1 : 0) : 1;
    $audience = isset($input['audience']) ? strtoupper(trim((string)$input['audience'])) : 'STUDENT';
    $translations = isset($input['translations']) && is_array($input['translations']) ? $input['translations'] : [];

    // Enforce English-only rule: Multilingual translations are handled automatically by the assistant
    if (isset($translations['en']) && is_array($translations['en'])) {
        $qEn = trim((string)($translations['en']['question'] ?? ''));
        $aEn = trim((string)($translations['en']['answer'] ?? ''));
        if (preg_match('/[\x{0900}-\x{097F}]/u', $qEn) || preg_match('/[\x{0900}-\x{097F}]/u', $aEn)) {
            Response::error("FAQs must be entered in English only. Multilingual translations are automatically handled by Quizora Assistant.", "ENGLISH_ONLY_REQUIRED", 422);
        }
    }

    $pdo = Database::getConnection();

    // Safe detection if audience column exists
    $hasAudCol = false;
    try {
        $colCheck = $pdo->query("SHOW COLUMNS FROM help_faqs LIKE 'audience'");
        if ($colCheck && $colCheck->fetch()) {
            $hasAudCol = true;
        }
    } catch (Throwable $t) {
        $hasAudCol = false;
    }

    if (!$hasAudCol && $audience === 'ADMIN' && $categoryKey === 'general') {
        $categoryKey = 'admin';
    }

    try {
        $pdo->beginTransaction();

        if ($faqId > 0) {
            $sql = $hasAudCol
                ? "UPDATE help_faqs SET category_key = :cat, audience = :aud, display_order = :ord, is_published = :pub WHERE id = :id"
                : "UPDATE help_faqs SET category_key = :cat, display_order = :ord, is_published = :pub WHERE id = :id";
            $params = [
                ':cat' => $categoryKey,
                ':ord' => $displayOrder,
                ':pub' => $isPublished,
                ':id' => $faqId
            ];
            if ($hasAudCol) {
                $params[':aud'] = $audience;
            }
            $upStmt = $pdo->prepare($sql);
            $upStmt->execute($params);
        } else {
            $sql = $hasAudCol
                ? "INSERT INTO help_faqs (category_key, audience, display_order, is_published, created_at) VALUES (:cat, :aud, :ord, :pub, NOW())"
                : "INSERT INTO help_faqs (category_key, display_order, is_published, created_at) VALUES (:cat, :ord, :pub, NOW())";
            $params = [
                ':cat' => $categoryKey,
                ':ord' => $displayOrder,
                ':pub' => $isPublished
            ];
            if ($hasAudCol) {
                $params[':aud'] = $audience;
            }
            $insStmt = $pdo->prepare($sql);
            $insStmt->execute($params);
            $faqId = (int)$pdo->lastInsertId();
        }

        // Save translations
        foreach (['en', 'hi', 'mr'] as $langCode) {
            if (isset($translations[$langCode]) && is_array($translations[$langCode])) {
                $t = $translations[$langCode];
                $q = trim((string)($t['question'] ?? ''));
                $a = trim((string)($t['answer'] ?? ''));

                if (!empty($q) && !empty($a)) {
                    $tStmt = $pdo->prepare("
                        INSERT INTO help_faq_translations (faq_id, language_code, question, answer)
                        VALUES (:faq_id, :lang, :q, :a)
                        ON DUPLICATE KEY UPDATE
                            question = VALUES(question),
                            answer = VALUES(answer)
                    ");
                    $tStmt->execute([
                        ':faq_id' => $faqId,
                        ':lang' => $langCode,
                        ':q' => $q,
                        ':a' => $a
                    ]);
                }
            }
        }

        $pdo->commit();

        Response::success("FAQ saved successfully", [
            'faq_id' => $faqId,
            'is_published' => (bool)$isPublished
        ]);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) {
            $pdo->rollBack();
        }
        Response::error("Failed to save FAQ: " . $e->getMessage(), "DB_ERROR", 500);
    }
}

// 3. DELETE method
if ($method === 'DELETE') {
    $faqId = isset($_GET['id']) ? (int)$_GET['id'] : 0;
    if ($faqId <= 0) {
        Response::error("Valid FAQ ID required", "INVALID_ID", 422);
    }
    $pdo = Database::getConnection();
    $delStmt = $pdo->prepare("DELETE FROM help_faqs WHERE id = :id");
    $delStmt->execute([':id' => $faqId]);
    Response::success("FAQ deleted successfully", ['faq_id' => $faqId]);
}

Response::error("Method not allowed", "METHOD_NOT_ALLOWED", 405);
