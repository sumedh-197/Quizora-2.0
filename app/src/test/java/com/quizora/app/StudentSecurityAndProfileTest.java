package com.quizora.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Locale;

public class StudentSecurityAndProfileTest {

    @Test
    public void testEmailMasking() {
        assertEquals("su***p@quizora.com", maskEmailHelper("sumedhp@quizora.com"));
        assertEquals("ad***n@example.org", maskEmailHelper("admin@example.org"));
        assertEquals("ab***@domain.com", maskEmailHelper("ab@domain.com"));
        assertEquals("a***@domain.com", maskEmailHelper("a@domain.com"));
        assertEquals("no_at_sign", maskEmailHelper("no_at_sign"));
    }

    @Test
    public void testInitialsExtraction() {
        assertEquals("JD", deriveInitials("John", "Doe", null));
        assertEquals("SP", deriveInitials("Sumedh", "Patil", null));
        assertEquals("AL", deriveInitials("", "", "Ada Lovelace"));
        assertEquals("AT", deriveInitials(null, null, "Alan Turing"));
        assertEquals("ST", deriveInitials(null, null, null));
    }

    @Test
    public void testPasswordValidationRules() {
        // Rule 1: Not empty
        assertTrue(isValidNewPassword("ValidPass123", "OldPass123", "ValidPass123"));

        // Rule 2: Minimum 6 chars
        assertFalse(isLengthValid("12345"));
        assertTrue(isLengthValid("123456"));

        // Rule 3: Cannot match current password
        assertFalse(isDifferentFromCurrent("SamePassword1", "SamePassword1"));
        assertTrue(isDifferentFromCurrent("NewPassword2", "OldPassword1"));

        // Rule 4: Match confirmation
        assertTrue(doesMatchConfirmation("Secret123", "Secret123"));
        assertFalse(doesMatchConfirmation("Secret123", "Secret124"));
    }

    private static String maskEmailHelper(String email) {
        if (email == null || !email.contains("@")) return email;
        int atIndex = email.indexOf('@');
        String username = email.substring(0, atIndex);
        String domain = email.substring(atIndex);
        if (username.length() <= 2) {
            return username + "***" + domain;
        }
        return username.charAt(0) + "" + username.charAt(1) + "***" + username.charAt(username.length() - 1) + domain;
    }

    private static String deriveInitials(String firstName, String lastName, String fullName) {
        String initials = "";
        String fName = firstName != null ? firstName.trim() : "";
        String lName = lastName != null ? lastName.trim() : "";
        if (!fName.isEmpty()) {
            initials += fName.substring(0, 1).toUpperCase(Locale.US);
        }
        if (!lName.isEmpty()) {
            initials += lName.substring(0, 1).toUpperCase(Locale.US);
        }
        if (initials.isEmpty() && fullName != null && !fullName.trim().isEmpty()) {
            String[] parts = fullName.trim().split("\\s+");
            if (parts.length > 0 && !parts[0].isEmpty()) {
                initials += parts[0].substring(0, 1).toUpperCase(Locale.US);
            }
            if (parts.length > 1 && !parts[parts.length - 1].isEmpty()) {
                initials += parts[parts.length - 1].substring(0, 1).toUpperCase(Locale.US);
            }
        }
        if (initials.isEmpty()) {
            initials = "ST";
        }
        return initials;
    }

    private static boolean isLengthValid(String password) {
        return password != null && password.length() >= 6;
    }

    private static boolean isDifferentFromCurrent(String newPass, String currentPass) {
        return newPass != null && !newPass.equals(currentPass);
    }

    private static boolean doesMatchConfirmation(String newPass, String confirmPass) {
        return newPass != null && newPass.equals(confirmPass);
    }

    private static boolean isValidNewPassword(String newPass, String currentPass, String confirmPass) {
        return isLengthValid(newPass) && isDifferentFromCurrent(newPass, currentPass) && doesMatchConfirmation(newPass, confirmPass);
    }
}
