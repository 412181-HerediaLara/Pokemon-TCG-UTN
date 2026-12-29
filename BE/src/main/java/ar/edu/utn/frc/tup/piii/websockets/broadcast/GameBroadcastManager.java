package ar.edu.utn.frc.tup.piii.websockets.broadcast;

import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;
import ar.edu.utn.frc.tup.piii.websockets.filter.FogOfWarFilter;
import ar.edu.utn.frc.tup.piii.websockets.message.ChatMessage;
import ar.edu.utn.frc.tup.piii.websockets.message.GameEventMessage;
import ar.edu.utn.frc.tup.piii.websockets.session.GameSessionManager;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class GameBroadcastManager {

    private final SimpMessagingTemplate messagingTemplate;
    private final FogOfWarFilter fogOfWarFilter;
    private final GameSessionManager sessionManager;
    private static final String GAME_TOPIC = "/topic/game/";

    public GameBroadcastManager(SimpMessagingTemplate messagingTemplate,
                                FogOfWarFilter fogOfWarFilter,
                                GameSessionManager sessionManager) {
        this.messagingTemplate = messagingTemplate;
        this.fogOfWarFilter = fogOfWarFilter;
        this.sessionManager = sessionManager;
    }

    public void registerSession(String sessionId, String gameId, String userId) {
        sessionManager.register(sessionId, gameId, userId);
    }

    public void broadcastWithFog(String gameId, GameStateDTO state, String eventType) {
        if (state == null || state.getPlayers() == null) {
            return;
        }
        for (String playerId : state.getPlayers().keySet()) {
            GameStateDTO filtered = fogOfWarFilter.filterForPlayer(state, playerId);
            messagingTemplate.convertAndSendToUser(playerId, "/queue/game-state",
                    GameEventMessage.of(eventType, filtered));
        }
    }

    public void broadcastGameOver(String gameId, MatchResultDTO result, String reason) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("result", result);
        payload.put("reason", reason);
        payload.put("gameId", gameId);
        messagingTemplate.convertAndSend(GAME_TOPIC + gameId,
                GameEventMessage.of(GameEventMessage.TYPE_GAME_OVER, payload));
    }

    public void broadcastChat(String gameId, ChatMessage chatMessage) {
        messagingTemplate.convertAndSend(
                GAME_TOPIC + gameId + "/chat",
                GameEventMessage.of("CHAT", chatMessage)
        );
    }

    public void broadcastLog(String gameId, String description) {
        messagingTemplate.convertAndSend(
                GAME_TOPIC + gameId,
                GameEventMessage.of("COMBAT_LOG", description)
        );
    }
}
