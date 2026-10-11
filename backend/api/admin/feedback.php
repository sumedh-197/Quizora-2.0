<?php
/**
 * Admin Feedback List API
 * GET /api/admin/feedback.php
 *
 * Retrieves all student feedback without requiring complaint-management workflows.
 * Provides summary analytics (average rating, count breakdown) along with full feedback list.
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

// Optional filters
$statusFilter = isset($_GET['status']) ? strtoupper(trim((string)$_GET['status'])) : null;
$categoryFilter = isset($_GET['category']) ? strtoupper(trim((string)$_GET['category'])) : null;
$ratingFilter = isset($_GET['rating']) && is_numeric($_GET['rating']) ? (int)$_GET['rating'] : null;
$search = isset($_GET['search']) ? trim((string)$_GET['search']) : null;

$query = "
    SELECT f.id, f.category, f.rating, f.message, f.status, f.admin_reply,
           f.created_at, f.resolved_at,
           u.id as student_id, u.first_name, u.last_name, u.email,
           c.class_name
    FROM feedbacks f
    JOIN users u ON u.id = f.student_id
    LEFT JOIN classes c ON c.id = u.class_id
";

$whereClauses = [];
$params = [];

if ($statusFilter && in_array($statusFilter, ['NEW', 'REVIEWED', 'RESOLVED'], true)) {
    $whereClauses[] = "f.status = :status";
    $params[':status'] = $statusFilter;
}

if ($categoryFilter && in_array($categoryFilter, ['TEST_EXPERIENCE', 'APP_PERFORMANCE', 'QUESTION_ERROR', 'GENERAL'], true)) {
    $whereClauses[] = "f.category = :category";
    $params[':category'] = $categoryFilter;
}

if ($ratingFilter !== null && $ratingFilter >= 1 && $ratingFilter <= 5) {
    $whereClauses[] = "f.rating = :rating";
    $params[':rating'] = $ratingFilter;
}

if ($search !== null && $search !== '') {
    $whereClauses[] = "(u.first_name LIKE :search OR u.last_name LIKE :search OR u.email LIKE :search OR f.message LIKE :search)";
    $params[':search'] = '%' . $search . '%';
}

if (!empty($whereClauses)) {
    $query .= " WHERE " . implode(" AND ", $whereClauses);
}

$query .= " ORDER BY f.created_at DESC";

$stmt = $pdo->prepare($query);
$stmt->execute($params);
$feedbacks = $stmt->fetchAll();

// Calculate summary stats across all feedback records
$summaryStmt = $pdo->query("
    SELECT 
        COUNT(*) as total_count,
        COALESCE(AVG(rating), 0.0) as average_rating,
        SUM(CASE WHEN rating = 5 THEN 1 ELSE 0 END) as stars_5,
        SUM(CASE WHEN rating = 4 THEN 1 ELSE 0 END) as stars_4,
        SUM(CASE WHEN rating = 3 THEN 1 ELSE 0 END) as stars_3,
        SUM(CASE WHEN rating = 2 THEN 1 ELSE 0 END) as stars_2,
        SUM(CASE WHEN rating = 1 THEN 1 ELSE 0 END) as stars_1,
        SUM(CASE WHEN category = 'TEST_EXPERIENCE' THEN 1 ELSE 0 END) as cat_test_experience,
        SUM(CASE WHEN category = 'APP_PERFORMANCE' THEN 1 ELSE 0 END) as cat_app_performance,
        SUM(CASE WHEN category = 'QUESTION_ERROR' THEN 1 ELSE 0 END) as cat_question_error,
        SUM(CASE WHEN category = 'GENERAL' THEN 1 ELSE 0 END) as cat_general
    FROM feedbacks
");
$summaryRow = $summaryStmt->fetch() ?: [];

$summary = [
    'total_count'    => (int)($summaryRow['total_count'] ?? 0),
    'average_rating' => round((float)($summaryRow['average_rating'] ?? 0.0), 1),
    'stars_5'        => (int)($summaryRow['stars_5'] ?? 0),
    'stars_4'        => (int)($summaryRow['stars_4'] ?? 0),
    'stars_3'        => (int)($summaryRow['stars_3'] ?? 0),
    'stars_2'        => (int)($summaryRow['stars_2'] ?? 0),
    'stars_1'        => (int)($summaryRow['stars_1'] ?? 0),
    'categories'     => [
        'TEST_EXPERIENCE' => (int)($summaryRow['cat_test_experience'] ?? 0),
        'APP_PERFORMANCE' => (int)($summaryRow['cat_app_performance'] ?? 0),
        'QUESTION_ERROR'  => (int)($summaryRow['cat_question_error'] ?? 0),
        'GENERAL'         => (int)($summaryRow['cat_general'] ?? 0)
    ]
];

Response::success("Feedback list retrieved", [
    'feedbacks' => $feedbacks,
    'summary'   => $summary
]);
