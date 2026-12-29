package ar.edu.utn.frc.tup.piii.services.auth;

import ar.edu.utn.frc.tup.piii.domains.entities.RefreshTokenEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.UserRole;
import ar.edu.utn.frc.tup.piii.dtos.common.LoginRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.RefreshTokenRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.RegisterRequestDTO;
import ar.edu.utn.frc.tup.piii.exceptions.AuthenticationException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.UserRepository;
import ar.edu.utn.frc.tup.piii.utils.auth.JwtTokenProvider;
import ar.edu.utn.frc.tup.piii.utils.auth.PasswordValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for AuthService.
 * The service creates its own BCryptPasswordEncoder internally, so we encode
 * RAW_PASSWORD at class-load time to produce a hash that the real encoder accepts.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Tests")
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private PasswordValidator passwordValidator;

    @InjectMocks
    private AuthService authService;

    private static final String RAW_PASSWORD = "ValidPass1!";
    private static final String ENCODED_PASSWORD = new BCryptPasswordEncoder().encode(RAW_PASSWORD);

    // helpers --------------------------------------------------------

    private UserEntity makeUser(String id, String username, int failedAttempts, LocalDateTime lockedUntil) {
        UserEntity u = new UserEntity();
        u.setId(id);
        u.setUsername(username);
        u.setEmail(username + "@test.com");
        u.setPasswordHash(ENCODED_PASSWORD);
        u.setRole(UserRole.PLAYER);
        u.setActive(true);
        u.setCreationDate(new Date());
        u.setFailedLoginAttempts(failedAttempts);
        u.setLockedUntil(lockedUntil);
        return u;
    }

    private RefreshTokenEntity makeRefreshToken(String token, String userId) {
        RefreshTokenEntity rt = new RefreshTokenEntity();
        rt.setId("rt-id");
        rt.setToken(token);
        rt.setUserId(userId);
        rt.setExpiryDate(LocalDateTime.now().plusDays(30));
        rt.setRevoked(false);
        return rt;
    }

    // ================================================================
    // register()
    // ================================================================

    @Test
    @DisplayName("register: should return 201 with tokens and user on valid request")
    void register_shouldReturnCreated_whenRequestIsValid() {
        RegisterRequestDTO req = RegisterRequestDTO.builder()
                .username("newuser").email("new@test.com").password(RAW_PASSWORD).build();
        UserEntity saved = makeUser("u-1", "newuser", 0, null);
        RefreshTokenEntity rt = makeRefreshToken("rt-abc", "u-1");

        when(userRepository.findByEmail("new@test.com")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("newuser")).thenReturn(Optional.empty());
        when(passwordValidator.validate(RAW_PASSWORD)).thenReturn(null);
        when(userRepository.save(any(UserEntity.class))).thenReturn(saved);
        when(jwtTokenProvider.generateToken("u-1", "newuser", "PLAYER")).thenReturn("access-tok");
        when(refreshTokenService.createRefreshToken("u-1")).thenReturn(rt);

        ResponseEntity<Map<String, Object>> resp = authService.register(req);

        assertEquals(HttpStatus.CREATED, resp.getStatusCode());
        assertNotNull(resp.getBody());
        assertEquals("access-tok", resp.getBody().get("accessToken"));
        assertEquals("rt-abc", resp.getBody().get("refreshToken"));
        assertNotNull(resp.getBody().get("user"));
    }

    @Test
    @DisplayName("register: should throw when email is already registered")
    void register_shouldThrow_whenEmailAlreadyRegistered() {
        RegisterRequestDTO req = RegisterRequestDTO.builder()
                .username("u").email("taken@test.com").password(RAW_PASSWORD).build();
        when(userRepository.findByEmail("taken@test.com"))
                .thenReturn(Optional.of(makeUser("u-1", "u", 0, null)));

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.register(req));
        assertEquals("Email already registered", ex.getMessage());
    }

    @Test
    @DisplayName("register: should throw when username is already taken")
    void register_shouldThrow_whenUsernameAlreadyTaken() {
        RegisterRequestDTO req = RegisterRequestDTO.builder()
                .username("taken").email("free@test.com").password(RAW_PASSWORD).build();
        when(userRepository.findByEmail("free@test.com")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("taken"))
                .thenReturn(Optional.of(makeUser("u-2", "taken", 0, null)));

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.register(req));
        assertEquals("Username already taken", ex.getMessage());
    }

    @Test
    @DisplayName("register: should throw when password fails validation")
    void register_shouldThrow_whenPasswordFailsValidation() {
        RegisterRequestDTO req = RegisterRequestDTO.builder()
                .username("u").email("e@test.com").password("weak").build();
        when(userRepository.findByEmail("e@test.com")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("u")).thenReturn(Optional.empty());
        when(passwordValidator.validate("weak")).thenReturn("Password must be at least 8 characters long");

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.register(req));
        assertEquals("Password must be at least 8 characters long", ex.getMessage());
    }

    // ================================================================
    // authenticate()
    // ================================================================

    @Test
    @DisplayName("authenticate: should return 200 with tokens when credentials are correct")
    void authenticate_shouldReturnOk_whenValidCredentials() {
        LoginRequestDTO req = LoginRequestDTO.builder()
                .username("user1").password(RAW_PASSWORD).build();
        UserEntity user = makeUser("u-3", "user1", 0, null);
        RefreshTokenEntity rt = makeRefreshToken("rt-xyz", "u-3");

        when(userRepository.findByUsername("user1")).thenReturn(Optional.of(user));
        when(jwtTokenProvider.generateToken("u-3", "user1", "PLAYER")).thenReturn("jwt-ok");
        when(refreshTokenService.createRefreshToken("u-3")).thenReturn(rt);

        ResponseEntity<Map<String, Object>> resp = authService.authenticate(req);

        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals("jwt-ok", resp.getBody().get("accessToken"));
        assertEquals("rt-xyz", resp.getBody().get("refreshToken"));
    }

    @Test
    @DisplayName("authenticate: should reset failedLoginAttempts after a successful login")
    void authenticate_shouldResetAttempts_whenLoginSucceeds() {
        LoginRequestDTO req = LoginRequestDTO.builder()
                .username("user1").password(RAW_PASSWORD).build();
        UserEntity user = makeUser("u-4", "user1", 3, null);
        RefreshTokenEntity rt = makeRefreshToken("rt-xyz", "u-4");

        when(userRepository.findByUsername("user1")).thenReturn(Optional.of(user));
        when(jwtTokenProvider.generateToken(anyString(), anyString(), anyString())).thenReturn("tok");
        when(refreshTokenService.createRefreshToken("u-4")).thenReturn(rt);

        authService.authenticate(req);

        assertEquals(0, user.getFailedLoginAttempts());
        assertNull(user.getLockedUntil());
    }

    @Test
    @DisplayName("authenticate: should not modify user state when failedAttempts is already 0 and no lock")
    void authenticate_shouldNotModifyState_whenAlreadyClean() {
        LoginRequestDTO req = LoginRequestDTO.builder()
                .username("clean").password(RAW_PASSWORD).build();
        UserEntity user = makeUser("u-c", "clean", 0, null);
        RefreshTokenEntity rt = makeRefreshToken("rt-c", "u-c");

        when(userRepository.findByUsername("clean")).thenReturn(Optional.of(user));
        when(jwtTokenProvider.generateToken(anyString(), anyString(), anyString())).thenReturn("t");
        when(refreshTokenService.createRefreshToken("u-c")).thenReturn(rt);

        authService.authenticate(req);

        assertEquals(0, user.getFailedLoginAttempts());
        assertNull(user.getLockedUntil());
    }

    @Test
    @DisplayName("authenticate: should throw when user does not exist")
    void authenticate_shouldThrow_whenUserNotFound() {
        LoginRequestDTO req = LoginRequestDTO.builder()
                .username("ghost").password(RAW_PASSWORD).build();
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.authenticate(req));
        assertEquals("Invalid username or password", ex.getMessage());
    }

    @Test
    @DisplayName("authenticate: should throw when account is currently locked")
    void authenticate_shouldThrow_whenAccountLocked() {
        LoginRequestDTO req = LoginRequestDTO.builder()
                .username("locked").password(RAW_PASSWORD).build();
        UserEntity locked = makeUser("u-l", "locked", 5, LocalDateTime.now().plusMinutes(10));
        when(userRepository.findByUsername("locked")).thenReturn(Optional.of(locked));

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.authenticate(req));
        assertTrue(ex.getMessage().contains("locked"));
    }

    @Test
    @DisplayName("authenticate: should throw and increment attempts when password is wrong")
    void authenticate_shouldThrowAndIncrementAttempts_whenPasswordIncorrect() {
        LoginRequestDTO req = LoginRequestDTO.builder()
                .username("user1").password("wrongpassword").build();
        UserEntity user = makeUser("u-5", "user1", 0, null);
        when(userRepository.findByUsername("user1")).thenReturn(Optional.of(user));

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.authenticate(req));

        assertEquals("Invalid username or password", ex.getMessage());
        assertEquals(1, user.getFailedLoginAttempts());
        assertNull(user.getLockedUntil());
    }

    @Test
    @DisplayName("authenticate: should lock account when the 5th failed attempt is reached")
    void authenticate_shouldLockAccount_whenMaxFailedAttemptsReached() {
        LoginRequestDTO req = LoginRequestDTO.builder()
                .username("user1").password("wrongpassword").build();
        UserEntity user = makeUser("u-6", "user1", 4, null);
        when(userRepository.findByUsername("user1")).thenReturn(Optional.of(user));

        assertThrows(AuthenticationException.class, () -> authService.authenticate(req));

        assertEquals(5, user.getFailedLoginAttempts());
        assertNotNull(user.getLockedUntil());
        assertTrue(user.getLockedUntil().isAfter(LocalDateTime.now()));
    }

    @Test
    @DisplayName("authenticate: should succeed when lock has already expired (lockedUntil in the past)")
    void authenticate_shouldSucceed_whenLockHasExpired() {
        LoginRequestDTO req = LoginRequestDTO.builder()
                .username("user1").password(RAW_PASSWORD).build();
        UserEntity user = makeUser("u-7", "user1", 5, LocalDateTime.now().minusMinutes(1));
        RefreshTokenEntity rt = makeRefreshToken("rt-e", "u-7");

        when(userRepository.findByUsername("user1")).thenReturn(Optional.of(user));
        when(jwtTokenProvider.generateToken(anyString(), anyString(), anyString())).thenReturn("tok");
        when(refreshTokenService.createRefreshToken("u-7")).thenReturn(rt);

        ResponseEntity<Map<String, Object>> resp = authService.authenticate(req);

        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals(0, user.getFailedLoginAttempts());
    }

    // ================================================================
    // refreshToken()
    // ================================================================

    @Test
    @DisplayName("refreshToken: should return new token pair when refresh token is valid")
    void refreshToken_shouldReturnNewTokens_whenRefreshTokenValid() {
        RefreshTokenRequestDTO req = RefreshTokenRequestDTO.builder()
                .refreshToken("old-rt").build();
        RefreshTokenEntity oldRt = makeRefreshToken("old-rt", "u-8");
        UserEntity user = makeUser("u-8", "user8", 0, null);
        RefreshTokenEntity newRt = makeRefreshToken("new-rt", "u-8");

        when(refreshTokenService.verifyRefreshToken("old-rt")).thenReturn(oldRt);
        when(userRepository.findById("u-8")).thenReturn(Optional.of(user));
        doNothing().when(refreshTokenService).revokeRefreshToken("old-rt");
        when(jwtTokenProvider.generateToken("u-8", "user8", "PLAYER")).thenReturn("new-access");
        when(refreshTokenService.createRefreshToken("u-8")).thenReturn(newRt);

        ResponseEntity<Map<String, Object>> resp = authService.refreshToken(req);

        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals("new-access", resp.getBody().get("accessToken"));
        assertEquals("new-rt", resp.getBody().get("refreshToken"));
        verify(refreshTokenService).revokeRefreshToken("old-rt");
    }

    @Test
    @DisplayName("refreshToken: should throw when request is null")
    void refreshToken_shouldThrow_whenRequestIsNull() {
        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.refreshToken(null));
        assertEquals("Refresh token is required", ex.getMessage());
    }

    @Test
    @DisplayName("refreshToken: should throw when refreshToken field is null")
    void refreshToken_shouldThrow_whenRefreshTokenFieldIsNull() {
        RefreshTokenRequestDTO req = RefreshTokenRequestDTO.builder().refreshToken(null).build();
        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.refreshToken(req));
        assertEquals("Refresh token is required", ex.getMessage());
    }

    @Test
    @DisplayName("refreshToken: should throw when the associated user no longer exists")
    void refreshToken_shouldThrow_whenUserNotFound() {
        RefreshTokenRequestDTO req = RefreshTokenRequestDTO.builder()
                .refreshToken("some-rt").build();
        RefreshTokenEntity rt = makeRefreshToken("some-rt", "missing-uid");
        when(refreshTokenService.verifyRefreshToken("some-rt")).thenReturn(rt);
        when(userRepository.findById("missing-uid")).thenReturn(Optional.empty());

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.refreshToken(req));
        assertEquals("User not found", ex.getMessage());
    }

    @Test
    @DisplayName("refreshToken: should throw when account is locked during token rotation")
    void refreshToken_shouldThrow_whenAccountLocked() {
        RefreshTokenRequestDTO req = RefreshTokenRequestDTO.builder()
                .refreshToken("some-rt").build();
        RefreshTokenEntity rt = makeRefreshToken("some-rt", "locked-uid");
        UserEntity locked = makeUser("locked-uid", "locked", 5, LocalDateTime.now().plusMinutes(10));

        when(refreshTokenService.verifyRefreshToken("some-rt")).thenReturn(rt);
        when(userRepository.findById("locked-uid")).thenReturn(Optional.of(locked));

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.refreshToken(req));
        assertTrue(ex.getMessage().contains("locked"));
        verify(refreshTokenService, never()).revokeRefreshToken(anyString());
    }

    // ================================================================
    // validateToken()
    // ================================================================

    @Test
    @DisplayName("validateToken: should return userId and username when token is valid")
    void validateToken_shouldReturnOk_whenTokenIsValid() {
        when(jwtTokenProvider.validateToken("good-jwt"))
                .thenReturn(JwtTokenProvider.ValidationResult.valid());
        when(jwtTokenProvider.getUserIdFromToken("good-jwt")).thenReturn("u-9");
        when(jwtTokenProvider.getUsernameFromToken("good-jwt")).thenReturn("user9");
        when(userRepository.existsById("u-9")).thenReturn(true);

        ResponseEntity<Map<String, Object>> resp = authService.validateToken("good-jwt");

        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals("u-9", resp.getBody().get("userId"));
        assertEquals("user9", resp.getBody().get("username"));
    }

    @Test
    @DisplayName("validateToken: should throw when token is null")
    void validateToken_shouldThrow_whenTokenIsNull() {
        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.validateToken(null));
        assertEquals("Token is required", ex.getMessage());
    }

    @Test
    @DisplayName("validateToken: should throw when token is invalid (e.g. expired)")
    void validateToken_shouldThrow_whenTokenIsInvalid() {
        when(jwtTokenProvider.validateToken("bad-jwt"))
                .thenReturn(JwtTokenProvider.ValidationResult.expired());

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.validateToken("bad-jwt"));
        assertEquals("Token has expired", ex.getMessage());
    }

    @Test
    @DisplayName("validateToken: should throw when user no longer exists in the database")
    void validateToken_shouldThrow_whenUserNoLongerExists() {
        when(jwtTokenProvider.validateToken("stale-jwt"))
                .thenReturn(JwtTokenProvider.ValidationResult.valid());
        when(jwtTokenProvider.getUserIdFromToken("stale-jwt")).thenReturn("gone-uid");
        when(jwtTokenProvider.getUsernameFromToken("stale-jwt")).thenReturn("gone");
        when(userRepository.existsById("gone-uid")).thenReturn(false);

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.validateToken("stale-jwt"));
        assertEquals("User no longer exists", ex.getMessage());
    }
}
