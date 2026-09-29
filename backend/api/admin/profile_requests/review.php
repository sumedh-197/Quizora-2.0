<?php
/**
 * Admin Review Profile Change Request API
 * POST /api/admin/profile_requests/review.php
 */

declare(strict_types=1);

require_once __DIR__ . '/../../../middleware/role_middleware.php';
require_once __DIR__ . '/../../../helpers/response.php';
require_once __DIR__ . '/../../../helpers/validator.php';
require_once __DIR__ . '/../../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error("Method not allowed. Use POST.", "METHOD_NOT_ALLOWED", 405);
}

$admin = RoleMiddleware::requireAdmin();
$input = Response::getJsonInput();

Validator::requireFields($input, ['request_id', 'action']);

$requestId = (int)$input['request_id'];
$action = strtoupper(trim((string)$input['action'])); // 'APPROVE' or 'REJECT'
$remarks = isset($input['remarks']) ? trim((string)$input['remarks']) : (isset($input['rejection_reason']) ? trim((string)$input['rejection_reason']) : null);

if (!in_array($action, ['APPROVE', 'REJECT'], true)) {
    Response::error("Action must be APPROVE or REJECT.", "INVALID_ACTION", 422);
}

$pdo = Database::getConnection();

$stmt = $pdo->prepare("SELECT * FROM profile_change_requests WHERE id = :id");
$stmt->execute([':id' => $requestId]);
$req = $stmt->fetch();

if (!$req) {
    Response::error("Profile change request not found.", "NOT_FOUND", 404);
}

if ($req['status'] !== 'PENDING') {
    Response::error("Request has already been processed with status: {$req['status']}.", "ALREADY_PROCESSED", 409);
}

$pdo->beginTransaction();

try {
    $newStatus = ($action === 'APPROVE') ? 'APPROVED' : 'REJECTED';

    $updateReq = $pdo->prepare("
        UPDATE profile_change_requests
        SET status = :status,
            admin_remarks = :remarks,
            reviewed_by_admin_id = :admin_id,
            reviewed_at = NOW()
        WHERE id = :id
    ");
    $updateReq->execute([
        ':status'   => $newStatus,
        ':remarks'  => $remarks,
        ':admin_id' => $admin['id'],
        ':id'       => $requestId
    ]);

    // If approved, apply requested changes to users table
    if ($action === 'APPROVE') {
        $changes = json_decode($req['requested_changes'], true);
        if (is_array($changes) && !empty($changes)) {
            $allowedColumns = ['first_name', 'middle_name', 'last_name', 'mobile_number', 'location', 'class_id'];
            $setParts = [];
            $updateParams = [':user_id' => $req['user_id']];

            foreach ($changes as $col => $val) {
                if (in_array($col, $allowedColumns, true)) {
                    $paramKey = ':' . $col;
                    $setParts[] = "{$col} = {$paramKey}";
                    $updateParams[$paramKey] = $val;
                }
            }

            if (!empty($setParts)) {
                $sql = "UPDATE users SET " . implode(', ', $setParts) . " WHERE id = :user_id";
                $userUpdate = $pdo->prepare($sql);
                $userUpdate->execute($updateParams);
            }
        }
    }

    // Send in-app notification to the student
    $notifTitle = ($action === 'APPROVE') ? "Profile Change Request Approved" : "Profile Change Request Rejected";
    $notifMsg = ($action === 'APPROVE') 
        ? "Your requested profile updates have been reviewed and approved by the administrator."
        : "Your requested profile updates were rejected by the administrator." . ($remarks ? " Reason: " . $remarks : "");

    $createNotif = $pdo->prepare("
        INSERT INTO notifications (title, message, category, target_role, created_by_admin_id)
        VALUES (:title, :msg, 'ACCOUNT', 'STUDENT', :admin_id)
    ");
    $createNotif->execute([
        ':title'    => $notifTitle,
        ':msg'      => $notifMsg,
        ':admin_id' => $admin['id']
    ]);
    $notifId = (int)$pdo->lastInsertId();

    $deliverNotif = $pdo->prepare("
        INSERT INTO user_notifications (user_id, notification_id, is_read)
        VALUES (:uid, :nid, 0)
    ");
    $deliverNotif->execute([
        ':uid' => $req['user_id'],
        ':nid' => $notifId
    ]);

    $pdo->commit();

    ActivityLogger::log($admin['id'], "PROFILE_REQ_{$newStatus}", 'PROFILE_REQUEST', $requestId, [
        'user_id' => $req['user_id'],
        'action'  => $action
    ]);

    Response::success("Profile change request has been {$newStatus}.");
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    error_log("Review profile request error: " . $e->getMessage());
    Response::error("Failed to process profile change request.", "PROCESS_FAILED", 500);
}
