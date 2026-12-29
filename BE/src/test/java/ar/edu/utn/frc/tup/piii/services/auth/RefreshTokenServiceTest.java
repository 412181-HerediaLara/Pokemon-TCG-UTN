package ar.edu.utn.frc.tup.piii.services.auth;

import ar.edu.utn.frc.tup.piii.domains.entities.RefreshTokenEntity;
import ar.edu.utn.frc.tup.piii.exceptions.AuthenticationException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for RefreshTokenService.
 * RefreshTokenService is instantiated manually because one constructor
 * parameter (@Value int) is a primitive that Mockito cannot inject.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("RefreshTokenService Tests")
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenService(refreshTokenRepository, 30);
    }

    // helper
    private RefreshTokenEntity buildToken(String token, String userId,
                                          boolean revoked, LocalDateTime expiry) {
        RefreshTokenEntity e = new RefreshTokenEntity();
        e.setId("rt-" + token);
        e.setToken(token);
        e.setUserId(userId);
        e.setRevoked(revoked);
        e.setExpiryDate(expiry);
        return e;
    }

    // --- createRefreshToken ------------------------------------------

    @Test
    @DisplayName("createRefreshToken: should persist and return a new RefreshTokenEntity")
    void createRefreshToken_shouldSaveAndReturn_whenCalledWithUserId() {
        String userId = "user-123";
        RefreshTokenEntity saved = buildToken("gen-token", userId, false, LocalDateTime.now().plusDays(30));
        when(refreshTokenRepository.save(any(RefreshTokenEntity.class))).thenReturn(saved);

        RefreshTokenEntity result = refreshTokenService.createRefreshToken(userId);

        assertNotNull(result);
        assertEquals(userId, result.getUserId());
        verify(refreshTokenRepository, times(1)).save(any(RefreshTokenEntity.class));
    }

    // --- findByToken -------------------------------------------------

    @Test
    @DisplayName("findByToken: should return Optional.of when token exists")
    void findByToken_shouldReturnPresent_whenTokenExists() {
        RefreshTokenEntity entity = buildToken("tok-1", "u1", false, LocalDateTime.now().plusDays(1));
        when(refreshTokenRepository.findByToken("tok-1")).thenReturn(Optional.of(entity));

        Optional<RefreshTokenEntity> result = refreshTokenService.findByToken("tok-1");

        assertTrue(result.isPresent());
        assertEquals("tok-1", result.get().getToken());
        verify(refreshTokenRepository).findByToken("tok-1");
    }

    @Test
    @DisplayName("findByToken: should return empty Optional when token is not found")
    void findByToken_shouldReturnEmpty_whenTokenNotFound() {
        when(refreshTokenRepository.findByToken("missing")).thenReturn(Optional.empty());

        Optional<RefreshTokenEntity> result = refreshTokenService.findByToken("missing");

        assertFalse(result.isPresent());
    }

    // --- verifyRefreshToken: happy path ------------------------------

    @Test
    @DisplayName("verifyRefreshToken: should return entity when token is valid, active and not expired")
    void verifyRefreshToken_shouldReturnToken_whenValidActiveNotExpired() {
        RefreshTokenEntity entity = buildToken("valid", "u1", false, LocalDateTime.now().plusDays(10));
        when(refreshTokenRepository.findByToken("valid")).thenReturn(Optional.of(entity));

        RefreshTokenEntity result = refreshTokenService.verifyRefreshToken("valid");

        assertNotNull(result);
        assertFalse(result.isRevoked());
    }

    // --- verifyRefreshToken: not found -------------------------------

    @Test
    @DisplayName("verifyRefreshToken: should throw AuthenticationException when token not found")
    void verifyRefreshToken_shouldThrow_whenTokenNotFound() {
        when(refreshTokenRepository.findByToken("ghost")).thenReturn(Optional.empty());

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> refreshTokenService.verifyRefreshToken("ghost"));
        assertEquals("Invalid refresh token", ex.getMessage());
    }

    // --- verifyRefreshToken: revoked ---------------------------------

    @Test
    @DisplayName("verifyRefreshToken: should throw AuthenticationException when token is revoked")
    void verifyRefreshToken_shouldThrow_whenTokenRevoked() {
        RefreshTokenEntity entity = buildToken("revoked", "u2", true, LocalDateTime.now().plusDays(10));
        when(refreshTokenRepository.findByToken("revoked")).thenReturn(Optional.of(entity));

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> refreshTokenService.verifyRefreshToken("revoked"));
        assertEquals("Refresh token has been revoked", ex.getMessage());
    }

    // --- verifyRefreshToken: expired ---------------------------------

    @Test
    @DisplayName("verifyRefreshToken: should throw AuthenticationException when token has expired")
    void verifyRefreshToken_shouldThrow_whenTokenExpired() {
        RefreshTokenEntity entity = buildToken("expired", "u3", false, LocalDateTime.now().minusDays(1));
        when(refreshTokenRepository.findByToken("expired")).thenReturn(Optional.of(entity));

        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> refreshTokenService.verifyRefreshToken("expired"));
        assertEquals("Refresh token has expired", ex.getMessage());
    }

    // --- revokeRefreshToken: token found -----------------------------

    @Test
    @DisplayName("revokeRefreshToken: should set revoked=true and save when token exists")
    void revokeRefreshToken_shouldRevokeAndSave_whenTokenFound() {
        RefreshTokenEntity entity = buildToken("live-tok", "u4", false, LocalDateTime.now().plusDays(5));
        when(refreshTokenRepository.findByToken("live-tok")).thenReturn(Optional.of(entity));
        when(refreshTokenRepository.save(entity)).thenReturn(entity);

        refreshTokenService.revokeRefreshToken("live-tok");

        assertTrue(entity.isRevoked());
        verify(refreshTokenRepository).save(entity);
    }

    // --- revokeRefreshToken: token absent (no-op) --------------------

    @Test
    @DisplayName("revokeRefreshToken: should do nothing when token does not exist")
    void revokeRefreshToken_shouldDoNothing_whenTokenNotFound() {
        when(refreshTokenRepository.findByToken("absent")).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> refreshTokenService.revokeRefreshToken("absent"));
        verify(refreshTokenRepository, never()).save(any());
    }

    // --- revokeAllUserTokens -----------------------------------------

    @Test
    @DisplayName("revokeAllUserTokens: should delegate revokeAllByUserId to repository")
    void revokeAllUserTokens_shouldCallRepository_withUserId() {
        doNothing().when(refreshTokenRepository).revokeAllByUserId("user-456");

        refreshTokenService.revokeAllUserTokens("user-456");

        verify(refreshTokenRepository).revokeAllByUserId("user-456");
    }

    // --- deleteExpiredTokens -----------------------------------------

    @Test
    @DisplayName("deleteExpiredTokens: should call deleteExpiredTokens on repository with a timestamp")
    void deleteExpiredTokens_shouldCallRepository_withCurrentTime() {
        doNothing().when(refreshTokenRepository).deleteExpiredTokens(any(LocalDateTime.class));

        refreshTokenService.deleteExpiredTokens();

        verify(refreshTokenRepository).deleteExpiredTokens(any(LocalDateTime.class));
    }
}
