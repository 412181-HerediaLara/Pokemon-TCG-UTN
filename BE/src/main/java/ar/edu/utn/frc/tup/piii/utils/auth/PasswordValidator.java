package ar.edu.utn.frc.tup.piii.utils.auth;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * SPEC-AUTH-005
 * Utility for password complexity validation
 */
@Component
public class PasswordValidator {

    private static final int MIN_LENGTH = 8;
    private static final Pattern UPPERCASE_PATTERN = Pattern.compile("[A-Z]");
    private static final Pattern LOWERCASE_PATTERN = Pattern.compile("[a-z]");
    private static final Pattern DIGIT_PATTERN = Pattern.compile("\\d");
    private static final Pattern SPECIAL_CHAR_PATTERN = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?`~]");

    /**
     * Validates password complexity
     * @param password the password to validate
     * @return null if valid, error message if invalid
     */
    public String validate(String password) {
        if (password == null || password.length() < MIN_LENGTH) {
            return "Password must be at least " + MIN_LENGTH + " characters long";
        }
        if (!UPPERCASE_PATTERN.matcher(password).find()) {
            return "Password must contain at least one uppercase letter";
        }
        if (!LOWERCASE_PATTERN.matcher(password).find()) {
            return "Password must contain at least one lowercase letter";
        }
        if (!DIGIT_PATTERN.matcher(password).find()) {
            return "Password must contain at least one digit";
        }
        if (!SPECIAL_CHAR_PATTERN.matcher(password).find()) {
            return "Password must contain at least one special character (!@#$%^&*()_+-=[]{};':\"\\|,.<>/?`~)";
        }
        return null;
    }

    public boolean isValid(String password) {
        return validate(password) == null;
    }
}