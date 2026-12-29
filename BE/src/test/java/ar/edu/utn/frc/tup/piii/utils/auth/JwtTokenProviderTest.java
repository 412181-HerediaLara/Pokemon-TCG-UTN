package ar.edu.utn.frc.tup.piii.utils.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for JwtTokenProvider.
 * Instantiates the class directly — no Spring context required.
 */
@DisplayName("JwtTokenProvider Tests")
class JwtTokenProviderTest {

    /** 32 ASCII chars = 32 bytes, satisfies HS256 minimum of 256 bits. */
    private static final String TEST_SECRET =
            Base64.getEncoder().encodeToString(
                    "test-secret-key-1234567890123456".getBytes(StandardCharsets.UTF_8));

    private static final long EXPIRATION_1H = 3_600_000L;

    private JwtTokenProvider provider;

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider(TEST_SECRET, EXPIRATION_1H);
    }

    // --- generateToken -----------------------------------------------

    @Test
    @DisplayName("generateToken: should return a non-null, non-blank compact JWT")
    void generateToken_shouldReturnNonNullToken_whenValidInputs() {
        String token = provider.generateToken("uid-1", "testuser", "PLAYER");
        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    // --- getUserIdFromToken ------------------------------------------

    @Test
    @DisplayName("getUserIdFromToken: should return the subject set during token generation")
    void getUserIdFromToken_shouldReturnUserId_whenValidToken() {
        String token = provider.generateToken("uid-42", "testuser", "PLAYER");
        assertEquals("uid-42", provider.getUserIdFromToken(token));
    }

    // --- getUsernameFromToken ----------------------------------------

    @Test
    @DisplayName("getUsernameFromToken: should return the username claim")
    void getUsernameFromToken_shouldReturnUsername_whenValidToken() {
        String token = provider.generateToken("uid-1", "mario", "PLAYER");
        assertEquals("mario", provider.getUsernameFromToken(token));
    }

    // --- getRoleFromToken --------------------------------------------

    @Test
    @DisplayName("getRoleFromToken: should return the role claim")
    void getRoleFromToken_shouldReturnRole_whenValidToken() {
        String token = provider.generateToken("uid-1", "mario", "ADMIN");
        assertEquals("ADMIN", provider.getRoleFromToken(token));
    }

    // --- validateToken: valid ----------------------------------------

    @Test
    @DisplayName("validateToken: should return valid result for a freshly generated token")
    void validateToken_shouldReturnValid_whenFreshToken() {
        String token = provider.generateToken("uid-1", "user", "PLAYER");
        JwtTokenProvider.ValidationResult result = provider.validateToken(token);
        assertTrue(result.isValid());
        assertNull(result.getErrorCode());
        assertNull(result.getErrorMessage());
    }

    // --- validateToken: expired (TOKEN_EXPIRED) ----------------------

    @Test
    @DisplayName("validateToken: should return TOKEN_EXPIRED when expiry is in the past")
    void validateToken_shouldReturnExpired_whenTokenAlreadyExpired() {
        JwtTokenProvider pastProvider = new JwtTokenProvider(TEST_SECRET, -3_600_000L);
        String token = pastProvider.generateToken("uid-1", "user", "PLAYER");

        JwtTokenProvider.ValidationResult result = provider.validateToken(token);

        assertFalse(result.isValid());
        assertEquals("TOKEN_EXPIRED", result.getErrorCode());
        assertEquals("Token has expired", result.getErrorMessage());
    }

    // --- validateToken: wrong key (INVALID_SIGNATURE) ----------------

    @Test
    @DisplayName("validateToken: should return INVALID_SIGNATURE when signed with a different key")
    void validateToken_shouldReturnInvalidSignature_whenDifferentSigningKey() {
        String otherSecret = Base64.getEncoder().encodeToString(
                "other-secret-key-9876543210987654".getBytes(StandardCharsets.UTF_8));
        JwtTokenProvider otherProvider = new JwtTokenProvider(otherSecret, EXPIRATION_1H);
        String foreignToken = otherProvider.generateToken("uid-1", "user", "PLAYER");

        JwtTokenProvider.ValidationResult result = provider.validateToken(foreignToken);

        assertFalse(result.isValid());
        assertEquals("INVALID_SIGNATURE", result.getErrorCode());
        assertEquals("Token signature is invalid", result.getErrorMessage());
    }

    // --- validateToken: malformed string (INVALID_SIGNATURE via MalformedJwtException) --

    @Test
    @DisplayName("validateToken: should return INVALID_SIGNATURE when token string is malformed")
    void validateToken_shouldReturnInvalidSignature_whenMalformedString() {
        JwtTokenProvider.ValidationResult result = provider.validateToken("not.a.real.jwt");
        assertFalse(result.isValid());
        assertEquals("INVALID_SIGNATURE", result.getErrorCode());
    }

    // --- validateToken: empty string (MALFORMED_TOKEN via IllegalArgumentException) ------

    @Test
    @DisplayName("validateToken: should return MALFORMED_TOKEN when token string is empty")
    void validateToken_shouldReturnMalformed_whenEmptyToken() {
        JwtTokenProvider.ValidationResult result = provider.validateToken("");
        assertFalse(result.isValid());
        assertEquals("MALFORMED_TOKEN", result.getErrorCode());
        assertEquals("Token is malformed", result.getErrorMessage());
    }

    // --- validateToken: unsigned JWT (alg:none) ----------------------

    @Test
    @DisplayName("validateToken: should return an error result for an unsigned (alg:none) JWT")
    void validateToken_shouldReturnError_whenUnsignedJwt() {
        // Plain JWT: header={"alg":"none"}, payload={"sub":"test"}, no signature
        String plainJwt = "eyJhbGciOiJub25lIn0.eyJzdWIiOiJ0ZXN0In0.";
        JwtTokenProvider.ValidationResult result = provider.validateToken(plainJwt);
        assertFalse(result.isValid());
        assertNotNull(result.getErrorCode());
    }

    // --- validateTokenSimple -----------------------------------------

    @Test
    @DisplayName("validateTokenSimple: should return true for a valid token")
    void validateTokenSimple_shouldReturnTrue_whenValidToken() {
        String token = provider.generateToken("uid-1", "user", "PLAYER");
        assertTrue(provider.validateTokenSimple(token));
    }

    @Test
    @DisplayName("validateTokenSimple: should return false for an invalid token")
    void validateTokenSimple_shouldReturnFalse_whenInvalidToken() {
        assertFalse(provider.validateTokenSimple("bad.token.string"));
    }

    // --- constructor: secret too short --------------------------------

    @Test
    @DisplayName("constructor: should throw IllegalStateException when secret decodes to fewer than 32 bytes")
    void constructor_shouldThrowIllegalStateException_whenSecretTooShort() {
        String shortSecret = Base64.getEncoder().encodeToString(
                "short".getBytes(StandardCharsets.UTF_8));
        assertThrows(IllegalStateException.class,
                () -> new JwtTokenProvider(shortSecret, EXPIRATION_1H));
    }

    // --- ValidationResult static factories ---------------------------

    @Test
    @DisplayName("ValidationResult.valid: isValid=true, error fields are null")
    void validationResult_valid_shouldHaveCorrectState() {
        JwtTokenProvider.ValidationResult r = JwtTokenProvider.ValidationResult.valid();
        assertTrue(r.isValid());
        assertNull(r.getErrorCode());
        assertNull(r.getErrorMessage());
    }

    @Test
    @DisplayName("ValidationResult.expired: isValid=false, code=TOKEN_EXPIRED")
    void validationResult_expired_shouldHaveCorrectState() {
        JwtTokenProvider.ValidationResult r = JwtTokenProvider.ValidationResult.expired();
        assertFalse(r.isValid());
        assertEquals("TOKEN_EXPIRED", r.getErrorCode());
        assertEquals("Token has expired", r.getErrorMessage());
    }

    @Test
    @DisplayName("ValidationResult.invalidSignature: isValid=false, code=INVALID_SIGNATURE")
    void validationResult_invalidSignature_shouldHaveCorrectState() {
        JwtTokenProvider.ValidationResult r = JwtTokenProvider.ValidationResult.invalidSignature();
        assertFalse(r.isValid());
        assertEquals("INVALID_SIGNATURE", r.getErrorCode());
        assertEquals("Token signature is invalid", r.getErrorMessage());
    }

    @Test
    @DisplayName("ValidationResult.unsupported: isValid=false, code=UNSUPPORTED_TOKEN")
    void validationResult_unsupported_shouldHaveCorrectState() {
        JwtTokenProvider.ValidationResult r = JwtTokenProvider.ValidationResult.unsupported();
        assertFalse(r.isValid());
        assertEquals("UNSUPPORTED_TOKEN", r.getErrorCode());
        assertEquals("Token format is not supported", r.getErrorMessage());
    }

    @Test
    @DisplayName("ValidationResult.malformed: isValid=false, code=MALFORMED_TOKEN")
    void validationResult_malformed_shouldHaveCorrectState() {
        JwtTokenProvider.ValidationResult r = JwtTokenProvider.ValidationResult.malformed();
        assertFalse(r.isValid());
        assertEquals("MALFORMED_TOKEN", r.getErrorCode());
        assertEquals("Token is malformed", r.getErrorMessage());
    }
}
