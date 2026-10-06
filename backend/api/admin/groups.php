<?php
/**
 * Admin Student Groups API
 * GET  /api/admin/groups.php -> List all student groups with member count (or group details + members if group_id provided)
 * POST /api/admin/groups.php -> Create new student group or Update group details (status, name, description)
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
    // If group_id specified, return full group details and roster
    if (isset($_GET['group_id']) && (int)$_GET['group_id'] > 0) {
        $groupId = (int)$_GET['group_id'];

        $stmt = $pdo->prepare("
            SELECT g.id, g.group_name, g.description, g.status, g.created_at, g.updated_at,
                   admin.first_name as created_by_first_name, admin.last_name as created_by_last_name
            FROM student_groups g
            JOIN users admin ON admin.id = g.created_by_admin_id
            WHERE g.id = :id
        ");
        $stmt->execute([':id' => $groupId]);
        $group = $stmt->fetch();

        if (!$group) {
            Response::error("Student group not found.", "GROUP_NOT_FOUND", 404);
        }

        // Fetch members across any class
        $search = isset($_GET['search']) ? trim((string)$_GET['search']) : null;
        $sortBy = isset($_GET['sort_by']) ? strtolower(trim((string)$_GET['sort_by'])) : 'name';
        $order = (isset($_GET['order']) && strtoupper(trim((string)$_GET['order'])) === 'DESC') ? 'DESC' : 'ASC';

        $memberSql = "
            SELECT sgm.id as membership_id, sgm.created_at as joined_at,
                   u.id as student_id, u.first_name, u.middle_name, u.last_name, u.email,
                   u.mobile_number, u.location, u.status as student_status,
                   c.class_name, c.academic_year
            FROM student_group_members sgm
            JOIN users u ON u.id = sgm.student_id
            LEFT JOIN classes c ON c.id = u.class_id
            WHERE sgm.group_id = :gid
        ";
        $params = [':gid' => $groupId];

        if ($search !== null && $search !== '') {
            $memberSql .= " AND CONCAT_WS(' ', u.first_name, u.middle_name, u.last_name, u.email, c.class_name) LIKE :search";
            $params[':search'] = '%' . $search . '%';
        }

        $sortMap = [
            'name'       => 'u.first_name ' . $order . ', u.last_name ' . $order,
            'email'      => 'u.email ' . $order,
            'class'      => 'c.class_name ' . $order,
            'joined_at'  => 'sgm.created_at ' . $order
        ];
        $memberSql .= " ORDER BY " . ($sortMap[$sortBy] ?? $sortMap['name']);

        $mStmt = $pdo->prepare($memberSql);
        $mStmt->execute($params);
        $members = $mStmt->fetchAll();

        $formattedMembers = array_map(function ($m) {
            return [
                'membership_id'  => (int)$m['membership_id'],
                'student_id'     => (int)$m['student_id'],
                'first_name'     => $m['first_name'],
                'middle_name'    => $m['middle_name'],
                'last_name'      => $m['last_name'],
                'full_name'      => trim($m['first_name'] . ' ' . ($m['middle_name'] ? $m['middle_name'] . ' ' : '') . $m['last_name']),
                'email'          => $m['email'],
                'mobile_number'  => $m['mobile_number'],
                'location'       => $m['location'],
                'student_status' => $m['student_status'],
                'class_name'     => $m['class_name'] ?? 'N/A',
                'academic_year'  => $m['academic_year'] ?? 'N/A',
                'joined_at'      => $m['joined_at']
            ];
        }, $members ?: []);

        $group['id'] = (int)$group['id'];
        $group['member_count'] = count($formattedMembers);
        $group['members'] = $formattedMembers;
        $group['created_by'] = trim($group['created_by_first_name'] . ' ' . $group['created_by_last_name']);

        Response::success("Group details retrieved", ['group' => $group]);
    }

    // Default: List all groups with search, sort and status filter
    $search = isset($_GET['search']) ? trim((string)$_GET['search']) : null;
    $status = isset($_GET['status']) ? strtoupper(trim((string)$_GET['status'])) : null;
    $sortBy = isset($_GET['sort_by']) ? strtolower(trim((string)$_GET['sort_by'])) : 'name';
    $order = (isset($_GET['order']) && strtoupper(trim((string)$_GET['order'])) === 'DESC') ? 'DESC' : 'ASC';

    $query = "
        SELECT g.id, g.group_name, g.description, g.status, g.created_at, g.updated_at,
               COUNT(u.id) as member_count
        FROM student_groups g
        LEFT JOIN student_group_members sgm ON sgm.group_id = g.id
        LEFT JOIN users u ON u.id = sgm.student_id AND u.status = 'ACTIVE'
        WHERE 1=1
    ";
    $params = [];

    if ($status && in_array($status, ['ACTIVE', 'INACTIVE'], true)) {
        $query .= " AND g.status = :status";
        $params[':status'] = $status;
    }

    if ($search !== null && $search !== '') {
        $query .= " AND CONCAT_WS(' ', g.group_name, g.description) LIKE :search";
        $params[':search'] = '%' . $search . '%';
    }

    $query .= " GROUP BY g.id";

    $sortMap = [
        'name'         => 'g.group_name ' . $order,
        'member_count' => 'member_count ' . $order,
        'status'       => 'g.status ' . $order,
        'created_at'   => 'g.created_at ' . $order
    ];
    $query .= " ORDER BY " . ($sortMap[$sortBy] ?? $sortMap['name']);

    $stmt = $pdo->prepare($query);
    $stmt->execute($params);
    $rows = $stmt->fetchAll();

    $groups = array_map(function ($r) {
        return [
            'id'           => (int)$r['id'],
            'group_name'   => $r['group_name'],
            'description'  => $r['description'],
            'status'       => $r['status'],
            'member_count' => (int)$r['member_count'],
            'created_at'   => $r['created_at'],
            'updated_at'   => $r['updated_at']
        ];
    }, $rows ?: []);

    Response::success("Student groups retrieved", ['groups' => $groups]);
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $input = Response::getJsonInput();
    if (!isset($input['group_name']) && isset($input['name'])) {
        $input['group_name'] = $input['name'];
    }

    if (isset($input['action']) && strtoupper(trim((string)$input['action'])) === 'DELETE') {
        $groupId = isset($input['group_id']) ? (int)$input['group_id'] : (isset($input['id']) ? (int)$input['id'] : 0);
        if ($groupId <= 0) {
            Response::error("Valid group_id is required.", "INVALID_GROUP_ID", 400);
        }
        $check = $pdo->prepare("SELECT id, group_name FROM student_groups WHERE id = :id");
        $check->execute([':id' => $groupId]);
        $grp = $check->fetch();
        if (!$grp) {
            Response::error("Group not found.", "GROUP_NOT_FOUND", 404);
        }
        $pdo->prepare("DELETE FROM student_groups WHERE id = :id")->execute([':id' => $groupId]);
        ActivityLogger::log($admin['id'], 'GROUP_DELETED', 'GROUP', $groupId, ['group_name' => $grp['group_name']]);
        Response::success("Group deleted successfully.", ['group_id' => $groupId]);
    }

    // Check if updating existing group
    if (isset($input['group_id']) && (int)$input['group_id'] > 0) {
        $groupId = (int)$input['group_id'];
        $check = $pdo->prepare("SELECT id FROM student_groups WHERE id = :id");
        $check->execute([':id' => $groupId]);
        if (!$check->fetch()) {
            Response::error("Group not found.", "GROUP_NOT_FOUND", 404);
        }

        $fields = [];
        $params = [':id' => $groupId];

        if (isset($input['group_name'])) {
            $name = trim((string)$input['group_name']);
            if (empty($name)) {
                Response::error("Group name cannot be blank.", "INVALID_NAME", 422);
            }
            // Check uniqueness
            $dup = $pdo->prepare("SELECT id FROM student_groups WHERE group_name = :name AND id != :id");
            $dup->execute([':name' => $name, ':id' => $groupId]);
            if ($dup->fetch()) {
                Response::error("Another group with this name already exists.", "DUPLICATE_GROUP_NAME", 409);
            }
            $fields[] = "group_name = :name";
            $params[':name'] = $name;
        }

        if (array_key_exists('description', $input)) {
            $fields[] = "description = :desc";
            $params[':desc'] = $input['description'] !== null ? trim((string)$input['description']) : null;
        }

        if (isset($input['status'])) {
            $st = strtoupper(trim((string)$input['status']));
            if (!in_array($st, ['ACTIVE', 'INACTIVE'], true)) {
                Response::error("Status must be ACTIVE or INACTIVE.", "INVALID_STATUS", 422);
            }
            $fields[] = "status = :st";
            $params[':st'] = $st;
        }

        if (empty($fields)) {
            Response::error("No fields to update.", "NO_FIELDS", 422);
        }

        $sql = "UPDATE student_groups SET " . implode(', ', $fields) . " WHERE id = :id";
        $pdo->prepare($sql)->execute($params);

        ActivityLogger::log($admin['id'], 'GROUP_UPDATED', 'GROUP', $groupId);

        Response::success("Group updated successfully.", ['group_id' => $groupId]);
    }

    // Creating a new group
    Validator::requireFields($input, ['group_name']);
    $groupName = trim((string)$input['group_name']);
    if (empty($groupName)) {
        Response::error("Group name cannot be empty.", "EMPTY_NAME", 422);
    }

    $description = isset($input['description']) ? trim((string)$input['description']) : null;

    // Check unique group name
    $dupCheck = $pdo->prepare("SELECT id FROM student_groups WHERE group_name = :name");
    $dupCheck->execute([':name' => $groupName]);
    if ($dupCheck->fetch()) {
        Response::error("A student group with this name already exists.", "DUPLICATE_GROUP_NAME", 409);
    }

    // Compulsory PIN verification for student group creation
    PinVerifier::verifyAdminPin($pdo, (int)$admin['id'], $input['pin'] ?? null, 'CREATE_GROUP');

    $pdo->beginTransaction();
    try {
        $insert = $pdo->prepare("
            INSERT INTO student_groups (group_name, description, status, created_by_admin_id)
            VALUES (:name, :desc, 'ACTIVE', :admin_id)
        ");
        $insert->execute([
            ':name'     => $groupName,
            ':desc'     => $description,
            ':admin_id' => $admin['id']
        ]);
        $groupId = (int)$pdo->lastInsertId();

        // Optional initial member list: student_ids array from ANY class
        if (isset($input['student_ids']) && is_array($input['student_ids']) && !empty($input['student_ids'])) {
            $studentIds = array_unique(array_filter(array_map('intval', $input['student_ids']), fn($id) => $id > 0));
            if (!empty($studentIds)) {
                $memberInsert = $pdo->prepare("
                    INSERT IGNORE INTO student_group_members (group_id, student_id, added_by_admin_id)
                    VALUES (:gid, :sid, :aid)
                ");
                foreach ($studentIds as $sid) {
                    $memberInsert->execute([
                        ':gid' => $groupId,
                        ':sid' => $sid,
                        ':aid' => $admin['id']
                    ]);
                }
            }
        }

        $pdo->commit();

        ActivityLogger::log($admin['id'], 'GROUP_CREATED', 'GROUP', $groupId, [
            'group_name' => $groupName
        ]);

        Response::success("Student group created successfully.", ['group_id' => $groupId], 201);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) {
            $pdo->rollBack();
        }
        error_log("Group creation failed: " . $e->getMessage());
        Response::error("Failed to create student group.", "GROUP_CREATE_FAILED", 500);
    }
}

if ($_SERVER['REQUEST_METHOD'] === 'DELETE') {
    $groupId = isset($_GET['group_id']) ? (int)$_GET['group_id'] : (isset($_GET['id']) ? (int)$_GET['id'] : 0);
    if ($groupId <= 0) {
        $raw = file_get_contents('php://input');
        $data = !empty($raw) ? json_decode($raw, true) : null;
        if (!empty($data['group_id'])) {
            $groupId = (int)$data['group_id'];
        }
    }
    if ($groupId <= 0) {
        Response::error("Valid group_id is required.", "INVALID_GROUP_ID", 400);
    }
    $check = $pdo->prepare("SELECT id, group_name FROM student_groups WHERE id = :id");
    $check->execute([':id' => $groupId]);
    $grp = $check->fetch();
    if (!$grp) {
        Response::error("Group not found.", "GROUP_NOT_FOUND", 404);
    }
    $pdo->prepare("DELETE FROM student_groups WHERE id = :id")->execute([':id' => $groupId]);
    ActivityLogger::log($admin['id'], 'GROUP_DELETED', 'GROUP', $groupId, ['group_name' => $grp['group_name']]);
    Response::success("Group deleted successfully.", ['group_id' => $groupId]);
}

Response::error("Method not allowed.", "METHOD_NOT_ALLOWED", 405);
