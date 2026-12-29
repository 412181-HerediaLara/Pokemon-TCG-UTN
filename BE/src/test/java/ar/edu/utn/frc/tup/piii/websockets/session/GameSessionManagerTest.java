package ar.edu.utn.frc.tup.piii.websockets.session;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class GameSessionManagerTest {

    private GameSessionManager sessionManager;

    @BeforeEach
    void setUp() {
        sessionManager = new GameSessionManager();
    }

    @Test
    void register_newSession_mapsCorrectly() {
        sessionManager.register("sess1", "game1", "player1");

        assertEquals("player1", sessionManager.getPlayerId("sess1"));
        assertEquals("game1", sessionManager.getGameId("sess1"));
        assertTrue(sessionManager.isGameActive("game1"));
        assertEquals(1, sessionManager.getActivePlayers("game1"));
    }

    @Test
    void register_multipleSessionsSameGame_allTracked() {
        sessionManager.register("sess1", "game1", "player1");
        sessionManager.register("sess2", "game1", "player2");

        assertEquals(2, sessionManager.getActivePlayers("game1"));
        assertEquals(Set.of("sess1", "sess2"), sessionManager.getPlayerSessions("game1"));
    }

    @Test
    void unregister_existingSession_removesFromAllMaps() {
        sessionManager.register("sess1", "game1", "player1");
        sessionManager.unregister("sess1");

        assertNull(sessionManager.getPlayerId("sess1"));
        assertNull(sessionManager.getGameId("sess1"));
        assertFalse(sessionManager.isGameActive("game1"));
    }

    @Test
    void unregister_nonexistentSession_noException() {
        sessionManager.unregister("unknown");
    }

    @Test
    void unregister_lastSessionForGame_cleansGameEntry() {
        sessionManager.register("sess1", "game1", "player1");
        sessionManager.unregister("sess1");

        assertFalse(sessionManager.isGameActive("game1"));
        assertEquals(0, sessionManager.getActivePlayers("game1"));
        assertTrue(sessionManager.getPlayerSessions("game1").isEmpty());
    }

    @Test
    void getPlayerSessions_activeGame_returnsSessionIds() {
        sessionManager.register("sess1", "game1", "player1");

        Set<String> sessions = sessionManager.getPlayerSessions("game1");
        assertEquals(Set.of("sess1"), sessions);
    }

    @Test
    void getPlayerSessions_unknownGame_returnsEmptySet() {
        assertTrue(sessionManager.getPlayerSessions("unknown").isEmpty());
    }

    @Test
    void getPlayerId_registeredSession_returnsPlayerId() {
        sessionManager.register("sess1", "game1", "player1");
        assertEquals("player1", sessionManager.getPlayerId("sess1"));
    }

    @Test
    void getGameId_registeredSession_returnsGameId() {
        sessionManager.register("sess1", "game1", "player1");
        assertEquals("game1", sessionManager.getGameId("sess1"));
    }

    @Test
    void isGameActive_withSessions_returnsTrue() {
        sessionManager.register("sess1", "game1", "player1");
        assertTrue(sessionManager.isGameActive("game1"));
    }

    @Test
    void isGameActive_noSessions_returnsFalse() {
        assertFalse(sessionManager.isGameActive("game1"));
    }

    @Test
    void getActivePlayers_multipleSessions_returnsCorrectCount() {
        sessionManager.register("sess1", "game1", "player1");
        sessionManager.register("sess2", "game1", "player2");
        assertEquals(2, sessionManager.getActivePlayers("game1"));
    }

    @Test
    void getActivePlayers_noSessions_returnsZero() {
        assertEquals(0, sessionManager.getActivePlayers("unknown"));
    }
}
