<?php
/**
 * api/admin/help/categories.php
 * Administrator management of Help Categories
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

// 1. GET: List categories
if ($method === 'GET') {
    $pdo = Database::getConnection();
    $stmt = $pdo->query("SELECT id, category_key, icon_name, display_order, is_active FROM help_categories ORDER BY display_order ASC");
    $cats = $stmt->fetchAll(PDO::FETCH_ASSOC);

    if (empty($cats)) {
        // Fallback to static categories
        $cats = ChatbotEngine::getCategories('en');
    }

    Response::success("Help categories retrieved", ['categories' => $cats]);
}

// 2. POST: Create or Update category
if ($method === 'POST') {
    $input = Response::getJsonInput();
    Validator::requireFields($input, ['category_key']);

    $categoryKey = trim((string)$input['category_key']);
    $iconName = !empty($input['icon_name']) ? trim((string)$input['icon_name']) : 'ic_help';
    $displayOrder = isset($input['display_order']) ? (int)$input['display_order'] : 0;
    $isActive = isset($input['is_active']) ? ((bool)$input['is_active'] ? 1 : 0) : 1;

    $pdo = Database::getConnection();
    $stmt = $pdo->prepare("
        INSERT INTO help_categories (category_key, icon_name, display_order, is_active, created_at)
        VALUES (:key, :icon, :ord, :act, NOW())
        ON DUPLICATE KEY UPDATE
            icon_name = VALUES(icon_name),
            display_order = VALUES(display_order),
            is_active = VALUES(is_active)
    ");
    $stmt->execute([
        ':key' => $categoryKey,
        ':icon' => $iconName,
        ':ord' => $displayOrder,
        ':act' => $isActive
    ]);

    Response::success("Category saved successfully", ['category_key' => $categoryKey]);
}

Response::error("Method not allowed", "METHOD_NOT_ALLOWED", 405);
