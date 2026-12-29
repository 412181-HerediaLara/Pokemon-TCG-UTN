package ar.edu.utn.frc.tup.piii.websockets.session;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class GameSessionEventListener {

    private final GameSessionManager sessionManager;

    @EventListener
    public void handleWebSocketDisconnect(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        if (sessionId != null) {
            String gameId = sessionManager.getGameId(sessionId);
            sessionManager.unregister(sessionId);
            log.info("WebSocket session {} disconnected from game {}", sessionId, gameId);
        }
    }
}
