<?php
/**
 * Public Classes API
 * GET /api/classes.php -> List active classes for student registration
 */

declare(strict_types=1);

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../helpers/response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    Response::error("Method not allowed. Use GET.", "METHOD_NOT_ALLOWED", 405);
}

$pdo = Database::getConnection();

$stmt = $pdo->prepare("
    SELECT id, class_name, academic_year, department
    FROM classes
    WHERE is_active = 1
    ORDER BY class_name ASC, academic_year DESC
");
$stmt->execute();
$classes = $stmt->fetchAll();

// Ensure clean integer casting and indexed array
$formattedClasses = array_values(array_map(function ($row) {
    return [
        'id'            => (int)$row['id'],
        'class_name'    => (string)$row['class_name'],
        'academic_year' => (string)$row['academic_year'],
        'department'    => $row['department'] !== null ? (string)$row['department'] : null,
        'is_active'     => true
    ];
}, $classes ?: []));

Response::success("Active classes retrieved", ['classes' => $formattedClasses]);
