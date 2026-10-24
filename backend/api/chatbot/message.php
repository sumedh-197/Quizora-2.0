<?php
/**
 * POST api/chatbot/message.php
 * Deterministic Multilingual Chatbot Conversation API with Database Persistence
 * Quizora 2.0 Backend
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/chatbot_engine.php';
require_once __DIR__ . '/../../config/database.php';

Response::init();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$currentUser = AuthMiddleware::authenticate();
$studentId = (int)$currentUser['id'];
$input = Response::getJsonInput();

$lang = isset($input['language']) ? trim((string)$input['language']) : ChatbotEngine::LANG_EN;
if (!in_array($lang, [ChatbotEngine::LANG_EN, ChatbotEngine::LANG_HI, ChatbotEngine::LANG_MR], true)) {
    $lang = ChatbotEngine::LANG_EN;
}

$action = isset($input['action']) ? strtoupper(trim((string)$input['action'])) : 'QUERY';
$problemKey = isset($input['problem_key']) ? trim((string)$input['problem_key']) : '';
$categoryKey = isset($input['category_key']) ? trim((string)$input['category_key']) : '';
$userQuery = isset($input['query']) ? trim((string)$input['query']) : (isset($input['message']) ? trim((string)$input['message']) : '');
$sessionId = !empty($input['session_id']) ? trim((string)$input['session_id']) : bin2hex(random_bytes(16));

// Database Conversation State Persistence
$conversationId = null;
$pdo = null;

try {
    $pdo = Database::getConnection();
    $convStmt = $pdo->prepare("
        SELECT id, status, current_category_key, current_problem_key, current_step_index 
        FROM help_conversations 
        WHERE student_id = :student_id AND session_id = :session_id 
        LIMIT 1
    ");
    $convStmt->execute([':student_id' => $studentId, ':session_id' => $sessionId]);
    $conv = $convStmt->fetch(PDO::FETCH_ASSOC);

    if (!$conv) {
        $insStmt = $pdo->prepare("
            INSERT INTO help_conversations 
            (student_id, session_id, language_code, current_category_key, current_problem_key, status, created_at, updated_at)
            VALUES 
            (:student_id, :session_id, :lang, :cat, :prob, 'ACTIVE', NOW(), NOW())
        ");
        $insStmt->execute([
            ':student_id' => $studentId,
            ':session_id' => $sessionId,
            ':lang' => $lang,
            ':cat' => !empty($categoryKey) ? $categoryKey : null,
            ':prob' => !empty($problemKey) ? $problemKey : null
        ]);
        $conversationId = (int)$pdo->lastInsertId();
    } else {
        $conversationId = (int)$conv['id'];
    }

    // Persist incoming user turn if query or explicit selection
    if (!empty($userQuery) || $action === 'SELECT_CATEGORY' || $action === 'SELECT_PROBLEM' || $action === 'SOLVED' || $action === 'UNSOLVED') {
        $userContent = !empty($userQuery) ? $userQuery : ($action . (!empty($problemKey) ? ": {$problemKey}" : (!empty($categoryKey) ? ": {$categoryKey}" : "")));
        $userMsgStmt = $pdo->prepare("
            INSERT INTO help_conversation_messages 
            (conversation_id, sender, message_type, content, payload_json, created_at)
            VALUES 
            (:conv_id, 'USER', 'TEXT', :content, :payload, NOW())
        ");
        $userMsgStmt->execute([
            ':conv_id' => $conversationId,
            ':content' => $userContent,
            ':payload' => json_encode($input)
        ]);
    }
} catch (Throwable $e) {
    error_log("Chatbot conversation persistence notice: " . $e->getMessage());
}

// Helper to record bot message and commit response
$dispatchResponse = function(string $statusMsg, array $data) use ($conversationId, $pdo, $sessionId, $lang, $categoryKey, $problemKey, $action): void {
    $data['session_id'] = $sessionId;

    if ($pdo && $conversationId) {
        try {
            $msgType = $data['type'] ?? 'TEXT';
            $botContent = $data['message'] ?? ($data['data']['title'] ?? $msgType);
            
            $botMsgStmt = $pdo->prepare("
                INSERT INTO help_conversation_messages 
                (conversation_id, sender, message_type, content, payload_json, created_at)
                VALUES 
                (:conv_id, 'BOT', :msg_type, :content, :payload, NOW())
            ");
            $botMsgStmt->execute([
                ':conv_id' => $conversationId,
                ':msg_type' => in_array($msgType, ['TEXT', 'OPTIONS', 'STEPS', 'DECISION', 'COMPLAINT_ACTION']) ? $msgType : 'TEXT',
                ':content' => is_string($botContent) ? $botContent : json_encode($botContent),
                ':payload' => json_encode($data)
            ]);

            $convStatus = 'ACTIVE';
            $outcome = null;
            if ($action === 'SOLVED') {
                $convStatus = 'RESOLVED';
                $outcome = 'SOLVED_BY_BOT';
            } elseif ($action === 'UNSOLVED') {
                $convStatus = 'ESCALATED';
                $outcome = 'ESCALATED_TO_COMPLAINT';
            }

            $updateStmt = $pdo->prepare("
                UPDATE help_conversations
                SET language_code = :lang,
                    current_category_key = COALESCE(:cat, current_category_key),
                    current_problem_key = COALESCE(:prob, current_problem_key),
                    status = :status,
                    resolution_outcome = COALESCE(:outcome, resolution_outcome),
                    updated_at = NOW()
                WHERE id = :id
            ");
            $updateStmt->execute([
                ':lang' => $lang,
                ':cat' => !empty($categoryKey) ? $categoryKey : null,
                ':prob' => !empty($problemKey) ? $problemKey : null,
                ':status' => $convStatus,
                ':outcome' => $outcome,
                ':id' => $conversationId
            ]);
        } catch (Throwable $e) {
            error_log("Chatbot message dispatch notice: " . $e->getMessage());
        }
    }

    Response::success($statusMsg, $data);
};

// 1. WELCOME INTENT
if ($action === 'WELCOME') {
    $categories = ChatbotEngine::getCategories($lang);
    $dispatchResponse("Welcome to Quizora Help", [
        'type' => 'WELCOME',
        'message' => ChatbotEngine::getWelcomeText($lang),
        'categories' => $categories,
        'options' => []
    ]);
}

// 2. CATEGORY SELECTION
if ($action === 'SELECT_CATEGORY' && !empty($categoryKey)) {
    $catalog = ChatbotEngine::getProblemCatalog();
    $matchedProblems = [];

    $unpublishedKeys = [];
    if ($pdo) {
        try {
            $unpubStmt = $pdo->query("SELECT problem_key FROM help_articles WHERE is_published = 0");
            $unpublishedKeys = $unpubStmt->fetchAll(PDO::FETCH_COLUMN) ?: [];
        } catch (Throwable $e) {}
    }

    foreach ($catalog as $key => $item) {
        if ($item['category'] === $categoryKey && !in_array($key, $unpublishedKeys, true)) {
            $matchedProblems[] = [
                'problem_key' => $key,
                'title' => $item['title'][$lang] ?? $item['title']['en'],
                'summary' => $item['summary'][$lang] ?? $item['summary']['en']
            ];
        }
    }

    if (empty($matchedProblems)) {
        $dispatchResponse("Category options", [
            'type' => 'TEXT',
            'message' => ($lang === 'mr' ? 'या श्रेणीत सध्या मार्गदर्शक उपलब्ध नाहीत. कृपया खालील पर्याय निवडा किंवा तक्रार नोंदवा.' :
                         ($lang === 'hi' ? 'इस श्रेणी में वर्तमान में कोई गाइड उपलब्ध नहीं है। कृपया नीचे से चुनें या शिकायत दर्ज करें।' :
                          'No active guides found in this category. You can choose another category or raise a complaint.')),
            'categories' => ChatbotEngine::getCategories($lang),
            'options' => [
                ['action' => 'RAISE_COMPLAINT', 'label' => ChatbotEngine::getLabel('btn_complaint', $lang)]
            ]
        ]);
    }

    $dispatchResponse("Category problems retrieved", [
        'type' => 'PROBLEM_LIST',
        'category_key' => $categoryKey,
        'message' => ($lang === 'mr' ? 'कृपया खालीलपैकी तुमची समस्या निवडा:' :
                     ($lang === 'hi' ? 'कृपया नीचे दी गई समस्याओं में से चुनें:' :
                      'Please select your specific issue:')),
        'problems' => $matchedProblems,
        'options' => []
    ]);
}

// 3. PROBLEM SELECTION
if (($action === 'SELECT_PROBLEM' || !empty($problemKey)) && $action !== 'SOLVED' && $action !== 'UNSOLVED') {
    $solution = ChatbotEngine::formatProblemResponse($problemKey, $lang);
    if ($solution) {
        $dispatchResponse("Problem guide retrieved", [
            'type' => 'TROUBLESHOOT_STEPS',
            'data' => $solution
        ]);
    }
}

// 4. RESOLUTION OUTCOMES
if ($action === 'SOLVED') {
    if ($pdo && $conversationId) {
        try {
            $pdo->prepare("UPDATE help_conversations SET current_step_index = 0 WHERE id = :id")->execute([':id' => $conversationId]);
        } catch (Throwable $ignored) {}
    }
    $dispatchResponse("Problem marked as solved", [
        'type' => 'RESOLVED',
        'message' => ChatbotEngine::getLabel('msg_solved', $lang),
        'consecutive_failures' => 0,
        'options' => [
            ['action' => 'WELCOME', 'label' => ($lang === 'mr' ? 'नवीन चॅट सुरू करा' : ($lang === 'hi' ? 'नया चैट शुरू करें' : 'Start New Chat'))]
        ]
    ]);
}

if ($action === 'UNSOLVED') {
    $dispatchResponse("Problem unresolved, escalating", [
        'type' => 'ESCALATION',
        'message' => ChatbotEngine::getLabel('msg_escalate', $lang),
        'problem_key' => $problemKey,
        'consecutive_failures' => 3,
        'prefill_context' => [
            'title' => !empty($problemKey) ? ('Issue with ' . ucwords(str_replace('_', ' ', $problemKey))) : 'Assistance Needed',
            'description' => !empty($problemKey) ? ('Followed troubleshooting steps for problem (' . $problemKey . '), but the issue remains unresolved.') : 'Troubleshooting steps did not solve my issue.',
            'category' => 'OTHER'
        ],
        'options' => [
            ['action' => 'RAISE_COMPLAINT', 'label' => ChatbotEngine::getLabel('btn_complaint', $lang)],
            ['action' => 'WELCOME', 'label' => ($lang === 'mr' ? 'इतर पर्याय पहा' : ($lang === 'hi' ? 'अन्य विकल्प देखें' : 'View Other Topics'))]
        ]
    ]);
}

// 5. FREEFORM QUERY MATCHING
if (!empty($userQuery)) {
    // Redact password or secret token attempts
    if (preg_match('/(password|secret|pin|otp)\s*[:=]\s*\S+/i', $userQuery)) {
        $dispatchResponse("Security prompt", [
            'type' => 'TEXT',
            'message' => ($lang === 'mr' ? 'कृपया सुरक्षेसाठी चॅटमध्ये पासवर्ड, पिन किंवा ओटीपी शेअर करू नका.' :
                         ($lang === 'hi' ? 'कृपया सुरक्षा कारणों से चैट में पासवर्ड, पिन या ओटीपी साझा न करें।' :
                          'For security, please never share passwords, PINs, or OTPs in chat.')),
            'categories' => ChatbotEngine::getCategories($lang),
            'options' => []
        ]);
    }

    $prevFailures = 0;
    if (isset($input['consecutive_failures']) && is_numeric($input['consecutive_failures'])) {
        $prevFailures = (int)$input['consecutive_failures'];
    } elseif ($conv && isset($conv['current_step_index'])) {
        $prevFailures = (int)$conv['current_step_index'];
    }

    $matchResult = ChatbotEngine::matchProblem($userQuery, $lang);

    if ($matchResult['status'] === 'EXACT') {
        if ($pdo && $conversationId) {
            try {
                $pdo->prepare("UPDATE help_conversations SET current_step_index = 0 WHERE id = :id")->execute([':id' => $conversationId]);
            } catch (Throwable $ignored) {}
        }
        $dispatchResponse("Problem matched", [
            'type' => 'TROUBLESHOOT_STEPS',
            'consecutive_failures' => 0,
            'data' => $matchResult['problem']
        ]);
    }

    if ($matchResult['status'] === 'FAQ_MATCH') {
        if ($pdo && $conversationId) {
            try {
                $pdo->prepare("UPDATE help_conversations SET current_step_index = 0 WHERE id = :id")->execute([':id' => $conversationId]);
            } catch (Throwable $ignored) {}
        }
        $faq = $matchResult['faq'];
        $dispatchResponse("FAQ matched", [
            'type' => 'FAQ_ANSWER',
            'consecutive_failures' => 0,
            'faq_id' => $faq['id'],
            'category_key' => $faq['category'],
            'question' => $faq['question'],
            'message' => $faq['answer'],
            'solve_prompt' => ChatbotEngine::getSolvePrompt($lang),
            'options' => [
                ['action' => 'SOLVED', 'label' => ChatbotEngine::getLabel('btn_solved', $lang)],
                ['action' => 'UNSOLVED', 'label' => ChatbotEngine::getLabel('btn_unsolved', $lang)]
            ]
        ]);
    }

    if ($matchResult['status'] === 'AMBIGUOUS') {
        if ($pdo && $conversationId) {
            try {
                $pdo->prepare("UPDATE help_conversations SET current_step_index = 0 WHERE id = :id")->execute([':id' => $conversationId]);
            } catch (Throwable $ignored) {}
        }
        $dispatchResponse("Multiple matches found", [
            'type' => 'AMBIGUOUS_CHOICE',
            'consecutive_failures' => 0,
            'message' => ($lang === 'mr' ? 'तुमच्या प्रश्नाशी संबंधित खालील मुद्दे सापडले आहेत. कृपया योग्य पर्याय निवडा:' :
                         ($lang === 'hi' ? 'आपके प्रश्न से संबंधित निम्न विकल्प मिले हैं। कृपया सही विकल्प चुनें:' :
                          'We found a few topics related to your query. Please select the intended one:')),
            'candidates' => $matchResult['candidates'],
            'options' => []
        ]);
    }

    // NO_MATCH: Track consecutive understanding failures
    $failCount = $prevFailures + 1;
    if ($pdo && $conversationId) {
        try {
            $pdo->prepare("UPDATE help_conversations SET current_step_index = :fail WHERE id = :id")
                ->execute([':fail' => $failCount, ':id' => $conversationId]);
        } catch (Throwable $ignored) {}
    }

    if ($failCount === 1) {
        // First understanding failure: politely request clarification, no escalation button yet
        $clarifyMsg = ($lang === 'mr' ? 'मला तुमचा प्रश्न व्यवस्थित समजला नाही. कृपया थोडा अधिक तपशील देऊन किंवा वेगळ्या शब्दांत पुन्हा विचारा.' :
                      ($lang === 'hi' ? 'मुझे आपका प्रश्न समझ नहीं आया। क्या आप कृपया अपनी समस्या को अधिक विस्तार से या किसी अन्य तरीके से लिख सकते हैं?' :
                       'I did not quite understand that. Could you please rephrase your question with a bit more detail?'));

        $dispatchResponse("Clarification requested (attempt 1)", [
            'type' => 'CLARIFY',
            'consecutive_failures' => 1,
            'message' => $clarifyMsg,
            'categories' => ChatbotEngine::getCategories($lang),
            'options' => []
        ]);
    }

    if ($failCount === 2) {
        // Second understanding failure: ask for clarification again, no escalation button yet
        $clarifyMsg2 = ($lang === 'mr' ? 'मला अजूनही तुमची अडचण समजण्यात अडचण येत आहे. कृपया वेगळ्या पद्धतीने विचारा किंवा खालील श्रेणींपैकी निवडा.' :
                       ($lang === 'hi' ? 'मुझे अभी भी आपकी बात समझने में कठिनाई हो रही है। कृपया किसी अन्य तरीके से पूछें या नीचे दी गई श्रेणियों में से चुनें।' :
                        'I am still having trouble understanding your query. Please try asking in a different way or choose a category below.'));

        $dispatchResponse("Clarification requested (attempt 2)", [
            'type' => 'CLARIFY',
            'consecutive_failures' => 2,
            'message' => $clarifyMsg2,
            'categories' => ChatbotEngine::getCategories($lang),
            'options' => []
        ]);
    }

    // Third (or subsequent) consecutive understanding failure: Offer complaint escalation!
    $escalateMsg = ($lang === 'mr' ? 'अनेक प्रयत्नांनंतरही मला तुमच्या प्रश्नाचे उत्तर सापडले नाही. आमच्या प्रशासकांकडून मदत मिळण्यासाठी तुम्ही अधिकृत तक्रार दाखल करू इच्छिता का?' :
                   ($lang === 'hi' ? 'कई प्रयासों के बाद भी मुझे आपके प्रश्न का उत्तर नहीं मिला। क्या आप एक औपचारिक सहायता शिकायत दर्ज करना चाहते हैं ताकि हमारे व्यवस्थापक आपकी मदद कर सकें?' :
                    'I was unable to find an answer to your question after multiple attempts. Would you like to raise a support complaint so an administrator can assist you?'));

    $dispatchResponse("Consecutive misunderstanding limit reached, offering escalation", [
        'type' => 'ESCALATION',
        'consecutive_failures' => $failCount,
        'message' => $escalateMsg,
        'prefill_context' => [
            'title' => mb_substr($userQuery, 0, 60),
            'description' => $userQuery,
            'category' => 'OTHER'
        ],
        'options' => [
            ['action' => 'RAISE_COMPLAINT', 'label' => ChatbotEngine::getLabel('btn_complaint', $lang)]
        ]
    ]);
}

// Default fallback
$dispatchResponse("Welcome fallback", [
    'type' => 'WELCOME',
    'message' => ChatbotEngine::getWelcomeText($lang),
    'categories' => ChatbotEngine::getCategories($lang),
    'options' => []
]);
