package ar.edu.utn.frc.tup.piii.websockets.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * SPEC-REALTIME-002
 * Message envelope for WebSocket game events.
 * Format: { "type": "GAME_STATE_UPDATE", "payload": {...}, "timestamp": "ISO8601" }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameEventMessage {
    private String type;
    private Object payload;
    private String timestamp;

    public static GameEventMessage of(String type, Object payload) {
        return new GameEventMessage(type, payload, Instant.now().toString());
    }

    public static final String TYPE_GAME_STATE = "GAME_STATE_UPDATE";
    public static final String TYPE_COMBAT_LOG = "COMBAT_LOG";
    public static final String TYPE_GAME_OVER = "GAME_OVER";
    public static final String TYPE_TURN_START = "TURN_START";
    public static final String TYPE_ERROR = "ERROR";
    public static final String TYPE_INFO = "INFO";
}
