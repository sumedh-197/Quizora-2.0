<?php
/**
 * Admin Central Review Request API
 * POST /api/admin/requests/review.php
 *
 * Supports approving or rejecting either:
 * - PROFILE_CHANGE: delegates to profile_requests/review.php logic
 * - REGISTRATION: delegates to approve_student.php / reject_student.php logic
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

$requestId   = (int)$input['request_id'];
$requestType = strtoupper(trim((string)($input['request_type'] ?? 'PROFILE_CHANGE')));
$action      = strtoupper(trim((string)$input['action'])); // 'APPROVE' or 'REJECT'
$remarks     = isset($input['remarks']) ? trim((string)$input['remarks']) : (isset($input['reason']) ? trim((string)$input['reason']) : null);

if (!in_array($action, ['APPROVE', 'REJECT'], true)) {
    Response::error("Action must be APPROVE or REJECT.", "INVALID_ACTION", 422);
}

$pdo = Database::getConnection();

if ($requestType === 'REGISTRATION') {
    $studentId = $requestId; // for registration requests, request_id is the student's user id
    if ($action === 'APPROVE') {
        $stmt = $pdo->prepare("SELECT id, role, email FROM users WHERE id = :id AND role = 'STUDENT'");
        $stmt->execute([':id' => $studentId]);
        $student = $stmt->fetch();
        if (!$student) {
            Response::error("Student record not found.", "STUDENT_NOT_FOUND", 404);
        }

        $update = $pdo->prepare("
            UPDATE users
            SET approval_status = 'APPROVED',
                approved_by_admin_id = :admin_id,
                approved_at = NOW(),
                rejection_reason = NULL
            WHERE id = :id
        ");
        $update->execute([':admin_id' => $admin['id'], ':id' => $studentId]);

        ActivityLogger::log($admin['id'], 'STUDENT_APPROVED', 'USER', $studentId, [
            'student_email' => $student['email']
        ]);

        Response::success("Student registration has been approved successfully.");
    } else {
        $reason = $remarks ?: "Registration rejected by institutional administrator.";
        $stmt = $pdo->prepare("SELECT id, role, email FROM users WHERE id = :id AND role = 'STUDENT'");
        $stmt->execute([':id' => $studentId]);
        $student = $stmt->fetch();
        if (!$student) {
            Response::error("Student record not found.", "STUDENT_NOT_FOUND", 404);
        }

        $update = $pdo->prepare("
            UPDATE users
            SET approval_status = 'REJECTED',
                rejection_reason = :reason,
                approved_by_admin_id = :admin_id,
                approved_at = NOW()
            WHERE id = :id
        ");
        $update->execute([
            ':reason'   => $reason,
            ':admin_id' => $admin['id'],
            ':id'       => $studentId
        ]);

        $pdo->prepare("UPDATE user_sessions SET is_active = 0, revoked_at = NOW() WHERE user_id = :id AND is_active = 1")
            ->execute([':id' => $studentId]);

        ActivityLogger::log($admin['id'], 'STUDENT_REJECTED', 'USER', $studentId, [
            'reason'        => $reason,
            'student_email' => $student['email']
        ]);

        Response::success("Student registration has been rejected.");
    }
} else {
    // PROFILE_CHANGE: forward to profile_requests/review.php logic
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

        // Notification to student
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

        $pdo->commit();

        ActivityLogger::log($admin['id'], "PROFILE_REQ_{$newStatus}", 'PROFILE_REQUEST', $requestId, [
            'action'  => $action,
            'remarks' => $remarks
        ]);

        Response::success("Profile change request has been {$newStatus}.");
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) {
            $pdo->rollBack();
        }
        error_log("Review profile request error: " . $e->getMessage());
        Response::error("Failed to process profile change request.", "PROCESS_FAILED", 500);
    }
}
