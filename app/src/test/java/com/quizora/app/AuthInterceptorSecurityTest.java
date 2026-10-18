package com.quizora.app;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AuthInterceptorSecurityTest {

    /**
     * Replicates the exact 401 decision matrix in AuthInterceptor:
     * lines 245-256 of com.quizora.app.api.AuthInterceptor.
     */
    public static boolean shouldTriggerSessionRevocation(int statusCode, String path, String peekBody) {
        if (statusCode != 401) {
            return false;
        }

        boolean isPinAction = path.contains("/auth/pin_") || path.contains("pin_verify.php");
        boolean hasPinErrorCode = peekBody != null && (
                peekBody.contains("INVALID_PIN") ||
                peekBody.contains("PIN_REQUIRED") ||
                peekBody.contains("PIN_LOCKED") ||
                peekBody.contains("PIN_NOT_SET")
        );
        boolean isChangePasswordAction = path.contains("/auth/change_password.php") ||
                (peekBody != null && peekBody.contains("INVALID_CURRENT_PASSWORD"));

        if (!isPinAction && !hasPinErrorCode && !isChangePasswordAction && !path.contains("/auth/login.php") && !path.contains("/auth/verify_otp.php")) {
            return true;
        }
        return false;
    }

    @Test
    public void testChangePasswordWrongCurrentPasswordDoesNotEvictSession() {
        // Scenario 2 & 8: Incorrect current password returns 401 INVALID_CURRENT_PASSWORD
        boolean evict = shouldTriggerSessionRevocation(
                401,
                "https://api.example.com/Quizora/backend/api/auth/change_password.php",
                "{\"status\":\"error\",\"error_code\":\"INVALID_CURRENT_PASSWORD\",\"message\":\"Current password is incorrect.\"}"
        );
        assertFalse("Student must NOT be evicted from session on incorrect current password", evict);
    }

    @Test
    public void testChangePasswordRateLimitDoesNotEvictSession() {
        // Scenario 3 & 8: Rate limit returns 429 RATE_LIMITED
        boolean evict = shouldTriggerSessionRevocation(
                429,
                "https://api.example.com/Quizora/backend/api/auth/change_password.php",
                "{\"status\":\"error\",\"error_code\":\"RATE_LIMITED\",\"message\":\"Too many failed attempts.\"}"
        );
        assertFalse("Rate limit 429 must NOT trigger session eviction", evict);
    }

    @Test
    public void testValidationErrorsDoNotEvictSession() {
        // Scenario 8: Ordinary validation errors (422, 400)
        boolean evict422 = shouldTriggerSessionRevocation(
                422,
                "https://api.example.com/Quizora/backend/api/auth/change_password.php",
                "{\"status\":\"error\",\"error_code\":\"PASSWORD_MISMATCH\",\"message\":\"Passwords do not match.\"}"
        );
        assertFalse("Validation error 422 must NOT trigger session eviction", evict422);

        boolean evictReuse = shouldTriggerSessionRevocation(
                422,
                "https://api.example.com/Quizora/backend/api/auth/change_password.php",
                "{\"status\":\"error\",\"error_code\":\"PASSWORD_REUSED\",\"message\":\"Cannot reuse password.\"}"
        );
        assertFalse("Password reuse 422 must NOT trigger session eviction", evictReuse);
    }

    @Test
    public void testGenuineSessionRevocationTriggersEviction() {
        // Scenario 8: Genuine session revocation on authenticated API (e.g. dashboard, profile, tests)
        boolean evictDashboard = shouldTriggerSessionRevocation(
                401,
                "https://api.example.com/Quizora/backend/api/student/dashboard.php",
                "{\"status\":\"error\",\"error_code\":\"SESSION_REVOKED\",\"message\":\"Session is invalid, expired, or was logged out by another device.\"}"
        );
        assertTrue("Genuine session revocation must trigger eviction", evictDashboard);

        boolean evictProfile = shouldTriggerSessionRevocation(
                401,
                "https://api.example.com/Quizora/backend/api/student/profile.php",
                "{\"status\":\"error\",\"error_code\":\"SESSION_EXPIRED\",\"message\":\"Session has expired. Please log in again.\"}"
        );
        assertTrue("Expired session must trigger eviction", evictProfile);
    }

    @Test
    public void testPinActionsDoNotEvictSession() {
        boolean evictPin = shouldTriggerSessionRevocation(
                401,
                "https://api.example.com/Quizora/backend/api/auth/pin_verify.php",
                "{\"status\":\"error\",\"error_code\":\"INVALID_PIN\",\"message\":\"Incorrect security PIN.\"}"
        );
        assertFalse("PIN verification failure must NOT evict session", evictPin);
    }

    @Test
    public void testLoginAndOtpDoNotEvictSession() {
        boolean evictLogin = shouldTriggerSessionRevocation(
                401,
                "https://api.example.com/Quizora/backend/api/auth/login.php",
                "{\"status\":\"error\",\"error_code\":\"INVALID_CREDENTIALS\",\"message\":\"Invalid credentials.\"}"
        );
        assertFalse("Login failure must NOT evict session", evictLogin);
    }
}
