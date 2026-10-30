<?php


declare(strict_types=1);

require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../config/mailer.php';
require_once __DIR__ . '/../../helpers/response.php';
require_once __DIR__ . '/../../helpers/validator.php';
require_once __DIR__ . '/../../helpers/activity_logger.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    Response::error(
        "Method not allowed. Use POST.",
        "METHOD_NOT_ALLOWED",
        405
    );
}

$input = Response::getJsonInput();

/*
|--------------------------------------------------------------------------
| Required Fields
|--------------------------------------------------------------------------
*/

Validator::requireFields($input, [
    'first_name',
    'last_name',
    'email',
    'mobile_number',
    'location',
    'class_id',
    'password',
    'confirm_password'
]);

/*
|--------------------------------------------------------------------------
| Read & Validate Input
|--------------------------------------------------------------------------
*/

$firstName = trim((string)$input['first_name']);

$middleName = isset($input['middle_name'])
    ? trim((string)$input['middle_name'])
    : null;

$lastName = trim((string)$input['last_name']);

$email = Validator::validateEmail(
    (string)$input['email']
);

$mobile = Validator::validateMobile(
    (string)$input['mobile_number']
);

$location = trim((string)$input['location']);

$classId = filter_var(
    $input['class_id'],
    FILTER_VALIDATE_INT
);

$password = (string)$input['password'];
$confirmPassword = (string)$input['confirm_password'];

/*
|--------------------------------------------------------------------------
| Basic Validation & Password Matching
|--------------------------------------------------------------------------
*/

if ($firstName === '') {
    Response::error(
        "First name is required.",
        "INVALID_FIRST_NAME",
        422
    );
}

if ($lastName === '') {
    Response::error(
        "Last name is required.",
        "INVALID_LAST_NAME",
        422
    );
}

if ($location === '') {
    Response::error(
        "Location is required.",
        "INVALID_LOCATION",
        422
    );
}

if ($classId === false || (int)$classId <= 0) {
    Response::error(
        "Please select a valid class.",
        "INVALID_CLASS",
        422
    );
}

$classId = (int)$classId;

Validator::validatePassword($password);

if ($password !== $confirmPassword) {
    Response::error(
        "Passwords do not match.",
        "PASSWORD_MISMATCH",
        422
    );
}

/*
|--------------------------------------------------------------------------
| Database
|--------------------------------------------------------------------------
*/

$pdo = Database::getConnection();

try {

    /*
    |--------------------------------------------------------------------------
    | 1. Verify Active Class
    |--------------------------------------------------------------------------
    */

    $classStmt = $pdo->prepare("
        SELECT
            id,
            class_name,
            academic_year
        FROM classes
        WHERE id = :id
          AND is_active = 1
        LIMIT 1
    ");

    $classStmt->execute([
        ':id' => $classId
    ]);

    $class = $classStmt->fetch();

    if (!$class) {
        Response::error(
            "Selected class does not exist or is inactive.",
            "INVALID_CLASS",
            422
        );
    }

    /*
    |--------------------------------------------------------------------------
    | 2. Check Existing Account / Retry Status
    |--------------------------------------------------------------------------
    */

    $userCheck = $pdo->prepare("
        SELECT
            id,
            role,
            is_email_verified,
            approval_status,
            status
        FROM users
        WHERE email = :email
        LIMIT 1
    ");

    $userCheck->execute([
        ':email' => $email
    ]);

    $existingUser = $userCheck->fetch();

    $isRetryPending = false;
    $targetUserId = 0;

    if ($existingUser) {
        $isVerified = (int)$existingUser['is_email_verified'] === 1;
        $approvalStatus = (string)$existingUser['approval_status'];

        // If user already verified or approved/rejected, protect against duplicate registration
        if ($isVerified || $approvalStatus !== STATUS_PENDING) {
            Response::error(
                "An account with this email address already exists.",
                "EMAIL_ALREADY_EXISTS",
                409
            );
        }

        // Existing unverified student with PENDING approval -> treat as incomplete registration retry
        $isRetryPending = true;
        $targetUserId = (int)$existingUser['id'];
    }

    /*
    |--------------------------------------------------------------------------
    | 3. Generate Password Hash
    |--------------------------------------------------------------------------
    */

    $passwordHash = password_hash(
        $password,
        PASSWORD_BCRYPT,
        [
            'cost' => 12
        ]
    );

    if ($passwordHash === false) {
        Response::error(
            "Unable to secure the account password.",
            "PASSWORD_HASH_FAILED",
            500
        );
    }

    /*
    |--------------------------------------------------------------------------
    | 4. Generate 6-Digit OTP
    |--------------------------------------------------------------------------
    */

    $otpCode = str_pad(
        (string)random_int(100000, 999999),
        6,
        '0',
        STR_PAD_LEFT
    );

    /*
     * OTP is stored only as a BCrypt hash.
     * Plain OTP is used only for the SMTP email.
     */
    $otpHash = password_hash(
        $otpCode,
        PASSWORD_BCRYPT
    );

    if ($otpHash === false) {
        Response::error(
            "Unable to generate verification code.",
            "OTP_GENERATION_FAILED",
            500
        );
    }

    $expiresAt = date(
        'Y-m-d H:i:s',
        time() + (OTP_EXPIRY_MINUTES * 60)
    );

    /*
    |--------------------------------------------------------------------------
    | 5. Persist User (Insert New or Update Pending) + OTP in Transaction
    |--------------------------------------------------------------------------
    */

    $pdo->beginTransaction();

    if ($isRetryPending) {
        // Update incomplete registration record with latest validated info & password
        $updateStmt = $pdo->prepare("
            UPDATE users
            SET first_name = :first_name,
                middle_name = :middle_name,
                last_name = :last_name,
                mobile_number = :mobile_number,
                location = :location,
                class_id = :class_id,
                password_hash = :password_hash,
                is_email_verified = 0,
                approval_status = :approval_status,
                status = :status
            WHERE id = :id
              AND email = :email
        ");

        $updateStmt->execute([
            ':first_name'      => $firstName,
            ':middle_name'     => $middleName,
            ':last_name'       => $lastName,
            ':mobile_number'   => $mobile,
            ':location'        => $location,
            ':class_id'        => $classId,
            ':password_hash'   => $passwordHash,
            ':approval_status' => STATUS_PENDING,
            ':status'          => USER_ACTIVE,
            ':id'              => $targetUserId,
            ':email'           => $email
        ]);
    } else {
        // Create new student record
        $stmt = $pdo->prepare("
            INSERT INTO users (
                role,
                first_name,
                middle_name,
                last_name,
                email,
                mobile_number,
                location,
                class_id,
                password_hash,
                is_email_verified,
                approval_status,
                status
            )
            VALUES (
                :role,
                :first_name,
                :middle_name,
                :last_name,
                :email,
                :mobile_number,
                :location,
                :class_id,
                :password_hash,
                0,
                :approval_status,
                :status
            )
        ");

        $stmt->execute([
            ':role'            => ROLE_STUDENT,
            ':first_name'      => $firstName,
            ':middle_name'     => $middleName,
            ':last_name'       => $lastName,
            ':email'           => $email,
            ':mobile_number'   => $mobile,
            ':location'        => $location,
            ':class_id'        => $classId,
            ':password_hash'   => $passwordHash,
            ':approval_status' => STATUS_PENDING,
            ':status'          => USER_ACTIVE
        ]);

        $targetUserId = (int)$pdo->lastInsertId();

        if ($targetUserId <= 0) {
            throw new RuntimeException(
                'Unable to create student account.'
            );
        }
    }

    /*
    |--------------------------------------------------------------------------
    | Invalidate Any Previous Unused Registration OTPs
    |--------------------------------------------------------------------------
    */

    $invalidateStmt = $pdo->prepare("
        UPDATE email_otps
        SET is_used = 1
        WHERE email = :email
          AND purpose = 'REGISTRATION'
          AND is_used = 0
    ");

    $invalidateStmt->execute([
        ':email' => $email
    ]);

    /*
    |--------------------------------------------------------------------------
    | Save New OTP
    |--------------------------------------------------------------------------
    */

    $otpInsert = $pdo->prepare("
        INSERT INTO email_otps (
            email,
            otp_hash,
            purpose,
            is_used,
            attempt_count,
            expires_at,
            created_at
        )
        VALUES (
            :email,
            :otp_hash,
            'REGISTRATION',
            0,
            0,
            :expires_at,
            NOW()
        )
    ");

    $otpInsert->execute([
        ':email'      => $email,
        ':otp_hash'   => $otpHash,
        ':expires_at' => $expiresAt
    ]);

    /*
    |--------------------------------------------------------------------------
    | Commit User + OTP
    |--------------------------------------------------------------------------
    */

    $pdo->commit();

    /*
    |--------------------------------------------------------------------------
    | 6. Send Real OTP Through Existing Gmail SMTP
    |--------------------------------------------------------------------------
    */

    $mailSent = Mailer::sendOtp(
        $email,
        $otpCode,
        $firstName
    );

    /*
    |--------------------------------------------------------------------------
    | IMPORTANT:
    | Never return success if SMTP failed.
    |--------------------------------------------------------------------------
    */

    if (!$mailSent) {

        /*
         * Invalidate the failed OTP so it cannot be used.
         * The account remains in pending unverified state so
         * retry or resend can be performed safely.
         */
        try {
            $invalidateFailedOtp = $pdo->prepare("
                UPDATE email_otps
                SET is_used = 1
                WHERE email = :email
                  AND purpose = 'REGISTRATION'
                  AND is_used = 0
            ");

            $invalidateFailedOtp->execute([
                ':email' => $email
            ]);
        } catch (Throwable $cleanupError) {
            error_log(
                'OTP cleanup after SMTP failure: ' .
                $cleanupError->getMessage()
            );
        }

        Response::error(
            "Registration was initiated, but the verification email could not be sent. Please check your connection and try again.",
            "OTP_EMAIL_FAILED",
            503
        );
    }

    /*
    |--------------------------------------------------------------------------
    | 7. Activity Log
    |--------------------------------------------------------------------------
    */

    try {
        ActivityLogger::log(
            $targetUserId,
            $isRetryPending ? 'STUDENT_REGISTRATION_RETRIED' : 'STUDENT_REGISTERED',
            'USER',
            $targetUserId,
            [
                'email' => $email,
                'class_id' => $classId
            ]
        );
    } catch (Throwable $logError) {
        /*
         * Activity logging failure must not make
         * a successful registration fail.
         */
        error_log(
            'Registration activity log failed: ' .
            $logError->getMessage()
        );
    }

    /*
    |--------------------------------------------------------------------------
    | 8. Success Response
    |--------------------------------------------------------------------------
    */

    Response::success(
        "Registration initiated successfully. A 6-digit verification code has been sent to your email.",
        [
            'user_id' => $targetUserId,
            'email' => $email,
            'is_email_verified' => false,
            'requires_otp' => true,
            'approval_status' => STATUS_PENDING
        ],
        201
    );

} catch (Throwable $e) {

    /*
    |--------------------------------------------------------------------------
    | Rollback
    |--------------------------------------------------------------------------
    */

    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }

    /*
     * Never expose internal exception details to the client.
     */
    error_log(
        "Registration error: " .
        $e->getMessage()
    );

    Response::error(
        "Failed to complete registration. Please try again.",
        "REGISTRATION_FAILED",
        500
    );
}
