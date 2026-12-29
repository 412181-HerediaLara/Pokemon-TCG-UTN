package ar.edu.utn.frc.tup.piii.utils.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for PasswordValidator.
 * Pure-logic class; no mocks needed.
 */
@DisplayName("PasswordValidator Tests")
class PasswordValidatorTest {

    private PasswordValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PasswordValidator();
    }

    // --- null / too short --------------------------------------------

    @Test
    @DisplayName("validate: should return length error when password is null")
    void validate_shouldReturnError_whenPasswordIsNull() {
        String result = validator.validate(null);
        assertNotNull(result);
        assertTrue(result.contains("8 characters"));
    }

    @Test
    @DisplayName("validate: should return length error when password is shorter than 8 chars")
    void validate_shouldReturnError_whenPasswordTooShort() {
        String result = validator.validate("Abc1!");
        assertNotNull(result);
        assertTrue(result.contains("8 characters"));
    }

    @Test
    @DisplayName("validate: should return length error when password is exactly 7 chars (boundary)")
    void validate_shouldReturnError_whenPasswordIs7Chars() {
        String result = validator.validate("Abc1!xy");
        assertNotNull(result);
        assertTrue(result.contains("8 characters"));
    }

    // --- missing uppercase -------------------------------------------

    @Test
    @DisplayName("validate: should return uppercase error when password has no uppercase letter")
    void validate_shouldReturnError_whenNoUppercase() {
        String result = validator.validate("alllower1!");
        assertNotNull(result);
        assertTrue(result.contains("uppercase"));
    }

    // --- missing lowercase -------------------------------------------

    @Test
    @DisplayName("validate: should return lowercase error when password has no lowercase letter")
    void validate_shouldReturnError_whenNoLowercase() {
        String result = validator.validate("ALLUPPER1!");
        assertNotNull(result);
        assertTrue(result.contains("lowercase"));
    }

    // --- missing digit -----------------------------------------------

    @Test
    @DisplayName("validate: should return digit error when password has no digit")
    void validate_shouldReturnError_whenNoDigit() {
        String result = validator.validate("NoDigits!");
        assertNotNull(result);
        assertTrue(result.contains("digit"));
    }

    // --- missing special character -----------------------------------

    @Test
    @DisplayName("validate: should return special-char error when password has no special character")
    void validate_shouldReturnError_whenNoSpecialChar() {
        String result = validator.validate("NoSpecial1");
        assertNotNull(result);
        assertTrue(result.contains("special character"));
    }

    // --- valid passwords (parameterized) ------------------------------

    @ParameterizedTest(name = "valid password: [{0}]")
    @ValueSource(strings = {
            "Valid1@pass",
            "SecureP@ss1",
            "Hello!World9",
            "Test#Pass1",
            "MyP@ssw0rd",
            "A1b!cdefghi"
    })
    @DisplayName("validate: should return null for fully compliant passwords")
    void validate_shouldReturnNull_whenPasswordIsValid(String password) {
        assertNull(validator.validate(password));
    }

    // --- various special characters (parameterized) ------------------

    @ParameterizedTest(name = "special char [{0}]")
    @ValueSource(strings = {
            "ValidPass1!",
            "ValidPass1@",
            "ValidPass1#",
            "ValidPass1$",
            "ValidPass1%",
            "ValidPass1^",
            "ValidPass1&",
            "ValidPass1*",
            "ValidPass1(",
            "ValidPass1_"
    })
    @DisplayName("validate: should accept various special characters")
    void validate_shouldReturnNull_forVariousSpecialChars(String password) {
        assertNull(validator.validate(password));
    }

    // --- isValid -----------------------------------------------------

    @Test
    @DisplayName("isValid: should return true when password meets all requirements")
    void isValid_shouldReturnTrue_whenValidPassword() {
        assertTrue(validator.isValid("Valid1@pass"));
    }

    @Test
    @DisplayName("isValid: should return false when password is too short")
    void isValid_shouldReturnFalse_whenTooShort() {
        assertFalse(validator.isValid("short"));
    }

    @Test
    @DisplayName("isValid: should return false when password is null")
    void isValid_shouldReturnFalse_whenPasswordIsNull() {
        assertFalse(validator.isValid(null));
    }

    @Test
    @DisplayName("isValid: should return false when password lacks a digit")
    void isValid_shouldReturnFalse_whenPasswordLacksDigit() {
        assertFalse(validator.isValid("NoDigits!Ab"));
    }
}
