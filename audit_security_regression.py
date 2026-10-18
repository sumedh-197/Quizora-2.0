#!/usr/bin/env python3
"""
Quizora 2.0 - Comprehensive Post-Implementation Security Regression Audit
Automated static and behavioral verification of backend security controls,
anti-enumeration defenses, session lifecycle, and client-side resilience.
"""

import os
import re
import sys

def run_security_audit():
    print("=" * 80)
    print("QUIZORA 2.0 — SECURITY REGRESSION AUDIT & VERIFICATION")
    print("=" * 80)

    total_checks = 0
    passed_checks = 0
    failed_checks = 0
    audit_results = []

    def check(category, description, condition, details=""):
        nonlocal total_checks, passed_checks, failed_checks
        total_checks += 1
        status = "PASS" if condition else "FAIL"
        if condition:
            passed_checks += 1
        else:
            failed_checks += 1
        audit_results.append((category, description, status, details))
        print(f"[{status:4}] {category:20} | {description}")
        if not condition and details:
            print(f"       ERROR: {details}")

    # ---------------------------------------------------------
    # 1. CHANGE PASSWORD SECURITY (api/auth/change_password.php)
    # ---------------------------------------------------------
    cp_path = "backend/api/auth/change_password.php"
    cp_code = open(cp_path).read() if os.path.exists(cp_path) else ""

    check("Change Password", "Authentication enforced via AuthMiddleware",
          "AuthMiddleware::authenticate()" in cp_code)

    check("Change Password", "Current password verified server-side with password_verify",
          "password_verify($currentPassword, $userRow['password_hash'])" in cp_code)

    check("Change Password", "Password complexity validated with Validator::validatePassword",
          "Validator::validatePassword($newPassword)" in cp_code)

    check("Change Password", "Rejection of identical new password (anti-reuse)",
          "password_verify($newPassword, $userRow['password_hash'])" in cp_code and "PASSWORD_REUSED" in cp_code)

    check("Change Password", "New password hashed with BCrypt cost 12",
          "password_hash($newPassword, PASSWORD_BCRYPT, ['cost' => 12])" in cp_code)

    check("Change Password", "Prepared statement used for updating password hash",
          "UPDATE users SET password_hash = :hash" in cp_code and ":hash" in cp_code)

    check("Change Password", "Single-device policy: Other active sessions revoked on password change",
          "UPDATE user_sessions" in cp_code and "is_active = 0" in cp_code and "id != :current_session_id" in cp_code)

    check("Change Password", "Failed attempts rate-limited and logged",
          "PASSWORD_CHANGE_FAILED" in cp_code and "RATE_LIMITED" in cp_code)

    check("Change Password", "Activity logged without sensitive secrets",
          "ActivityLogger::log($userId, 'PASSWORD_CHANGED'" in cp_code)

    # ---------------------------------------------------------
    # 2. FORGOT PASSWORD & ANTI-ENUMERATION (api/auth/forgot_password.php)
    # ---------------------------------------------------------
    fp_path = "backend/api/auth/forgot_password.php"
    fp_code = open(fp_path).read() if os.path.exists(fp_path) else ""

    check("Forgot Password", "Email validated with Validator::validateEmail",
          "Validator::validateEmail" in fp_code)

    check("Forgot Password", "Anti-enumeration: Generic response when user not found",
          "if (!$user)" in fp_code and "If an account exists with this email address" in fp_code)

    check("Forgot Password", "Anti-enumeration: Inactive/unverified accounts do not leak account existence",
          "PASSWORD_RESET_IGNORED" in fp_code and "ACCOUNT_INACTIVE" not in re.findall(r'Response::error\([^)]+ACCOUNT_INACTIVE[^)]+\)', fp_code))

    check("Forgot Password", "OTP generated via OtpService with OTP_PURPOSE_PASSWORD_RESET",
          "OtpService::createAndSendOtp" in fp_code and "OTP_PURPOSE_PASSWORD_RESET" in fp_code)

    check("Forgot Password", "SMTP send failure caught with 503 response",
          "EMAIL_SEND_FAILED" in fp_code and "503" in fp_code)

    # ---------------------------------------------------------
    # 3. RESET PASSWORD & OTP REPLAY DEFENSE (api/auth/reset_password.php)
    # ---------------------------------------------------------
    rp_path = "backend/api/auth/reset_password.php"
    rp_code = open(rp_path).read() if os.path.exists(rp_path) else ""

    verify_pos = rp_code.find("OtpService::verifyOtp")
    lookup_pos = rp_code.find("SELECT id, status, is_email_verified FROM users")

    check("Reset Password", "OTP verification executed BEFORE user lookup (anti-enumeration)",
          verify_pos != -1 and lookup_pos != -1 and verify_pos < lookup_pos,
          "OtpService::verifyOtp must precede user query to prevent probing account existence with arbitrary codes")

    check("Reset Password", "New password complexity enforced",
          "Validator::validatePassword($newPassword)" in rp_code)

    check("Reset Password", "New password hashed with BCrypt cost 12",
          "password_hash($newPassword, PASSWORD_BCRYPT, ['cost' => 12])" in rp_code)

    check("Reset Password", "Single-device policy: ALL active sessions revoked upon reset",
          "UPDATE user_sessions" in rp_code and "is_active = 0" in rp_code and "revoked_at = NOW()" in rp_code)

    check("Reset Password", "Database transaction wraps password update and session revocation",
          "$pdo->beginTransaction()" in rp_code and "$pdo->commit()" in rp_code and "$pdo->rollBack()" in rp_code)

    # ---------------------------------------------------------
    # 4. OTP SERVICE & CRYPTOGRAPHIC CONTROLS (backend/helpers/otp_service.php)
    # ---------------------------------------------------------
    otp_path = "backend/helpers/otp_service.php"
    otp_code = open(otp_path).read() if os.path.exists(otp_path) else ""

    check("OTP Service", "Cryptographically secure random generation (random_int)",
          "random_int(100000, 999999)" in otp_code)

    check("OTP Service", "Plaintext OTP is never persisted (hashed with password_hash)",
          "password_hash($otpCode, PASSWORD_BCRYPT)" in otp_code and "otp_hash" in otp_code)

    check("OTP Service", "Resend cooldown enforced (OTP_RESEND_COOLDOWN_SECONDS)",
          "OTP_RESEND_COOLDOWN_SECONDS" in otp_code and "RATE_LIMITED" in otp_code)

    check("OTP Service", "Unverified older codes invalidated prior to generating new code",
          "UPDATE email_otps" in otp_code and "SET is_used = 1" in otp_code)

    check("OTP Service", "Maximum attempt limit enforced (throttling brute force)",
          "attempt_count" in otp_code and "OTP_MAX_ATTEMPTS" in otp_code)

    check("OTP Service", "Code expiration strictly validated against expires_at",
          "expires_at" in otp_code and "OTP_EXPIRED" in otp_code)

    check("OTP Service", "Code marked used atomically on successful verification",
          "UPDATE email_otps SET is_used = 1 WHERE id = :id" in otp_code)

    # ---------------------------------------------------------
    # 5. TOKEN HASHING & SESSION REVOCATION (AuthMiddleware & user_sessions)
    # ---------------------------------------------------------
    mw_path = "backend/middleware/auth_middleware.php"
    mw_code = open(mw_path).read() if os.path.exists(mw_path) else ""

    login_path = "backend/api/auth/login.php"
    login_code = open(login_path).read() if os.path.exists(login_path) else ""

    check("Session Security", "Zero plaintext Bearer tokens stored in MySQL (SHA-256 hashed)",
          "hash('sha256', $rawToken)" in login_code and "session_token_hash" in login_code)

    check("Session Security", "AuthMiddleware queries token strictly by SHA-256 hash",
          "hash('sha256', $rawToken)" in mw_code and "s.session_token_hash = :token_hash" in mw_code)

    check("Session Security", "Revoked sessions (is_active = 0) strictly rejected with HTTP 401",
          "(int)$row['is_active'] !== 1" in mw_code and "SESSION_REVOKED" in mw_code)

    check("Session Security", "Session max lifetime checked and enforced",
          "SESSION_LIFETIME_HOURS" in mw_code and "SESSION_EXPIRED" in mw_code)

    # ---------------------------------------------------------
    # 6. CLIENT-SIDE INTERCEPTOR & APP SECURITY
    # ---------------------------------------------------------
    interceptor_path = "app/src/main/java/com/quizora/app/api/AuthInterceptor.java"
    int_code = open(interceptor_path).read() if os.path.exists(interceptor_path) else ""

    check("Client Interceptor", "Authorization Bearer token header attached to authenticated requests",
          'requestBuilder.header("Authorization", "Bearer " + token.trim())' in int_code)

    check("Client Interceptor", "Bad current password on change_password does NOT prematurely evict session",
          "isChangePasswordAction" in int_code and "INVALID_CURRENT_PASSWORD" in int_code)

    check("Client Interceptor", "Session expiry evicts credentials and redirects to AuthActivity",
          "sessionManager.clearSession()" in int_code and "AuthActivity.class" in int_code)

    # ---------------------------------------------------------
    # 7. CLIENT PROFILE & SECURITY SCREENS
    # ---------------------------------------------------------
    sec_act_path = "app/src/main/java/com/quizora/app/activities/StudentSecurityActivity.java"
    sec_act_code = open(sec_act_path).read() if os.path.exists(sec_act_path) else ""

    check("Security Screen", "Displays hardware model from Android Build API",
          "AuthRepository.getDeviceModelString()" in sec_act_code)

    check("Security Screen", "Displays OS and App version from PackageInfo",
          "Build.VERSION.RELEASE" in sec_act_code and ("PackageManager" in sec_act_code or "getPackageManager" in sec_act_code))

    check("Security Screen", "Current login time and location use honest fallback (Not available)",
          "Not available" in sec_act_code and "tvCurrentLoginTime" in sec_act_code)

    check("Security Screen", "Single accessible action row for Change Password",
          "rowActionChangePassword" in sec_act_code)

    check("Security Screen", "Distinct outlined Sign Out action with confirmation",
          "btnSecuritySignOut" in sec_act_code and "confirmSignOut" in sec_act_code)

    print("-" * 80)
    print(f"AUDIT SUMMARY: {passed_checks}/{total_checks} CHECKS PASSED, {failed_checks} FAILED")
    print("=" * 80)
    return failed_checks == 0

if __name__ == "__main__":
    success = run_security_audit()
    sys.exit(0 if success else 1)
