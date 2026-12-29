package ar.edu.utn.frc.tup.piii.websockets.session;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SPEC-REALTIME-001, SPEC-PERSISTENCE-003
 * Tracks active WebSocket sessions per game and per player.
 * Thread-safe: all maps are ConcurrentHashMap.
 */
@Slf4j
@Component
public class GameSessionManager {

    private final ConcurrentHashMap<String, Set<String>> gameSessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> sessionToGame = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> sessionToPlayer = new ConcurrentHashMap<>();

    public void register(String sessionId, String gameId, String playerId) {
        gameSessions.computeIfAbsent(gameId, k -> ConcurrentHashMap.newKeySet()).add(sessionId);
        sessionToGame.put(sessionId, gameId);
        sessionToPlayer.put(sessionId, playerId);
        log.debug("WebSocket session {} registered for game {} (player {})", sessionId, gameId, playerId);
    }

    public void unregister(String sessionId) {
        String gameId = sessionToGame.remove(sessionId);
        sessionToPlayer.remove(sessionId);
        if (gameId != null) {
            Set<String> sessions = gameSessions.get(gameId);
            if (sessions != null) {
                sessions.remove(sessionId);
                if (sessions.isEmpty()) {
                    gameSessions.remove(gameId);
                }
            }
        }
        log.debug("WebSocket session {} unregistered", sessionId);
    }

    public Set<String> getPlayerSessions(String gameId) {
        return gameSessions.getOrDefault(gameId, Set.of());
    }

    public String getPlayerId(String sessionId) {
        return sessionToPlayer.get(sessionId);
    }

    public String getGameId(String sessionId) {
        return sessionToGame.get(sessionId);
    }

    public boolean isGameActive(String gameId) {
        return gameSessions.containsKey(gameId)
                && !gameSessions.get(gameId).isEmpty();
    }

    public int getActivePlayers(String gameId) {
        Set<String> sessions = gameSessions.get(gameId);
        return sessions != null ? sessions.size() : 0;
    }
}
