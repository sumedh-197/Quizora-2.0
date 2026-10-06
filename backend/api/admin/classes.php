<?php
/**
 * Admin Classes API
 * GET  /api/admin/classes.php -> List all classes
 * POST /api/admin/classes.php -> Create new academic class
 */

declare(strict_types=1);

require_once __DIR__ . '/../../middleware/role_middleware.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';
require_once __DIR__ . '/../../helpers/pin_verifier.php';

$admin = RoleMiddleware::requireAdmin();
$pdo = Database::getConnection();

if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    // If class_id is supplied, return specific class details and student roster
    if (isset($_GET['class_id']) && (int)$_GET['class_id'] > 0) {
        $classId = (int)$_GET['class_id'];
        $classStmt = $pdo->prepare("
            SELECT id, class_name, academic_year, department, is_active, created_at, updated_at
            FROM classes
            WHERE id = :id
        ");
        $classStmt->execute([':id' => $classId]);
        $class = $classStmt->fetch();

        if (!$class) {
            Response::error("Class not found.", "CLASS_NOT_FOUND", 404);
        }

        // Students in this class
        $search = isset($_GET['search']) ? trim((string)$_GET['search']) : null;
        $status = isset($_GET['status']) ? strtoupper(trim((string)$_GET['status'])) : null;
        $sortBy = isset($_GET['sort_by']) ? strtolower(trim((string)$_GET['sort_by'])) : 'name';
        $order = (isset($_GET['order']) && strtoupper(trim((string)$_GET['order'])) === 'DESC') ? 'DESC' : 'ASC';

        $studentSql = "
            SELECT u.id, u.first_name, u.middle_name, u.last_name, u.email, u.mobile_number,
                   u.location, u.approval_status, u.status, u.is_email_verified, u.created_at
            FROM users u
            WHERE u.class_id = :class_id AND u.role = 'STUDENT'
        ";
        $params = [':class_id' => $classId];

        if ($status && in_array($status, ['ACTIVE', 'INACTIVE'], true)) {
            $studentSql .= " AND u.status = :status";
            $params[':status'] = $status;
        }

        if ($search !== null && $search !== '') {
            $studentSql .= " AND CONCAT_WS(' ', u.first_name, u.middle_name, u.last_name, u.email, u.mobile_number) LIKE :search";
            $params[':search'] = '%' . $search . '%';
        }

        // Sorting
        $allowedSorts = [
            'name'       => 'u.first_name ' . $order . ', u.last_name ' . $order,
            'email'      => 'u.email ' . $order,
            'status'     => 'u.status ' . $order,
            'created_at' => 'u.created_at ' . $order
        ];
        $studentSql .= " ORDER BY " . ($allowedSorts[$sortBy] ?? $allowedSorts['name']);

        $studentStmt = $pdo->prepare($studentSql);
        $studentStmt->execute($params);
        $students = $studentStmt->fetchAll();

        $formattedStudents = array_map(function ($s) {
            return [
                'id'                => (int)$s['id'],
                'first_name'        => $s['first_name'],
                'middle_name'       => $s['middle_name'],
                'last_name'         => $s['last_name'],
                'full_name'         => trim($s['first_name'] . ' ' . ($s['middle_name'] ? $s['middle_name'] . ' ' : '') . $s['last_name']),
                'email'             => $s['email'],
                'mobile_number'     => $s['mobile_number'],
                'location'          => $s['location'],
                'approval_status'   => $s['approval_status'],
                'status'            => $s['status'],
                'is_email_verified' => (int)$s['is_email_verified'] === 1,
                'created_at'        => $s['created_at']
            ];
        }, $students ?: []);

        $class['id'] = (int)$class['id'];
        $class['is_active'] = (int)$class['is_active'] === 1;
        $class['student_count'] = count($formattedStudents);
        $class['students'] = $formattedStudents;

        Response::success("Class details retrieved", ['class' => $class]);
    }

    // Default: list all classes with optional search, year filter, status filter, and sort
    $search = isset($_GET['search']) ? trim((string)$_GET['search']) : null;
    $academicYear = isset($_GET['academic_year']) ? trim((string)$_GET['academic_year']) : null;
    $isActive = isset($_GET['is_active']) ? trim((string)$_GET['is_active']) : null;

    $query = "
        SELECT c.id, c.class_name, c.academic_year, c.department, c.is_active, c.created_at,
               COUNT(u.id) as student_count
        FROM classes c
        LEFT JOIN users u ON u.class_id = c.id AND u.role = 'STUDENT' AND u.status = 'ACTIVE'
        WHERE 1=1
    ";
    $params = [];

    if ($academicYear !== null && $academicYear !== '') {
        $query .= " AND c.academic_year = :year";
        $params[':year'] = $academicYear;
    }

    if ($isActive !== null && $isActive !== '') {
        $query .= " AND c.is_active = :is_active";
        $params[':is_active'] = (int)(bool)$isActive;
    }

    if ($search !== null && $search !== '') {
        $query .= " AND CONCAT_WS(' ', c.class_name, c.department, c.academic_year) LIKE :search";
        $params[':search'] = '%' . $search . '%';
    }

    $query .= " GROUP BY c.id ORDER BY c.academic_year DESC, c.class_name ASC";

    $stmt = $pdo->prepare($query);
    $stmt->execute($params);
    $classes = $stmt->fetchAll();

    $formattedClasses = array_map(function ($c) {
        return [
            'id'            => (int)$c['id'],
            'class_name'    => $c['class_name'],
            'academic_year' => $c['academic_year'],
            'department'    => $c['department'],
            'is_active'     => (int)$c['is_active'] === 1,
            'student_count' => (int)$c['student_count'],
            'created_at'    => $c['created_at']
        ];
    }, $classes ?: []);

    Response::success("Classes retrieved", ['classes' => $formattedClasses]);
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $input = Response::getJsonInput();

    // Check if updating an existing class
    if (isset($input['class_id']) && (int)$input['class_id'] > 0) {
        $classId = (int)$input['class_id'];
        $checkStmt = $pdo->prepare("SELECT id FROM classes WHERE id = :id");
        $checkStmt->execute([':id' => $classId]);
        if (!$checkStmt->fetch()) {
            Response::error("Class not found.", "CLASS_NOT_FOUND", 404);
        }

        $fields = [];
        $params = [':id' => $classId];

        if (isset($input['class_name'])) {
            $fields[] = "class_name = :cname";
            $params[':cname'] = trim((string)$input['class_name']);
        } elseif (isset($input['name'])) {
            $fields[] = "class_name = :cname";
            $params[':cname'] = trim((string)$input['name']);
        }
        if (isset($input['academic_year'])) {
            $fields[] = "academic_year = :year";
            $params[':year'] = trim((string)$input['academic_year']);
        }
        if (array_key_exists('department', $input)) {
            $fields[] = "department = :dept";
            $params[':dept'] = $input['department'] !== null ? trim((string)$input['department']) : null;
        }
        if (isset($input['is_active'])) {
            $fields[] = "is_active = :active";
            $params[':active'] = (int)(bool)$input['is_active'];
        }

        if (empty($fields)) {
            Response::error("No fields to update.", "NO_UPDATE_FIELDS", 422);
        }

        $updateSql = "UPDATE classes SET " . implode(', ', $fields) . " WHERE id = :id";
        $pdo->prepare($updateSql)->execute($params);

        ActivityLogger::log($admin['id'], 'CLASS_UPDATED', 'CLASS', $classId);

        Response::success("Class updated successfully.", ['class_id' => $classId]);
    }

    if (empty($input['class_name']) && !empty($input['name'])) {
        $input['class_name'] = $input['name'];
    }

    Validator::requireFields($input, ['class_name', 'academic_year']);

    $className = trim((string)$input['class_name']);
    $academicYear = trim((string)$input['academic_year']);
    $department = isset($input['department']) ? trim((string)$input['department']) : null;
    $isActive = isset($input['is_active']) ? (int)(bool)$input['is_active'] : 1;

    // Check unique class_name + academic_year
    $dupCheck = $pdo->prepare("SELECT id FROM classes WHERE class_name = :cname AND academic_year = :year");
    $dupCheck->execute([':cname' => $className, ':year' => $academicYear]);
    if ($dupCheck->fetch()) {
        Response::error("A class with this name and academic year already exists.", "DUPLICATE_CLASS", 409);
    }

    // Compulsory PIN verification for class creation
    PinVerifier::verifyAdminPin($pdo, (int)$admin['id'], $input['pin'] ?? null, 'CREATE_CLASS');

    $insert = $pdo->prepare("
        INSERT INTO classes (class_name, academic_year, department, is_active)
        VALUES (:cname, :year, :dept, :active)
    ");
    $insert->execute([
        ':cname'  => $className,
        ':year'   => $academicYear,
        ':dept'   => $department,
        ':active' => $isActive
    ]);

    $newId = (int)$pdo->lastInsertId();

    ActivityLogger::log($admin['id'], 'CLASS_CREATED', 'CLASS', $newId, [
        'class_name'    => $className,
        'academic_year' => $academicYear
    ]);

    Response::success("Class created successfully", ['class_id' => $newId], 201);
}

if ($_SERVER['REQUEST_METHOD'] === 'DELETE') {
    require_once __DIR__ . '/classes/delete.php';
    exit;
}

Response::error("Method not allowed. Use GET, POST or DELETE.", "METHOD_NOT_ALLOWED", 405);
