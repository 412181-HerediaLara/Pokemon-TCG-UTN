package ar.edu.utn.frc.tup.piii.websockets.message;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class GameEventMessageTest {

    @Test
    void of_validTypeAndPayload_returnsMessageWithTimestamp() {
        GameEventMessage msg = GameEventMessage.of("GAME_STATE", "payload");

        assertEquals("GAME_STATE", msg.getType());
        assertEquals("payload", msg.getPayload());
        assertNotNull(msg.getTimestamp());
    }

    @Test
    void of_nullPayload_createsMessage() {
        GameEventMessage msg = GameEventMessage.of("INFO", null);

        assertEquals("INFO", msg.getType());
        assertNull(msg.getPayload());
    }

    @Test
    void of_constants_haveExpectedValues() {
        assertEquals("GAME_STATE_UPDATE", GameEventMessage.TYPE_GAME_STATE);
        assertEquals("COMBAT_LOG", GameEventMessage.TYPE_COMBAT_LOG);
        assertEquals("GAME_OVER", GameEventMessage.TYPE_GAME_OVER);
        assertEquals("TURN_START", GameEventMessage.TYPE_TURN_START);
        assertEquals("ERROR", GameEventMessage.TYPE_ERROR);
        assertEquals("INFO", GameEventMessage.TYPE_INFO);
    }

    @Test
    void constructor_allArgs_createsValidMessage() {
        GameEventMessage msg = new GameEventMessage("TEST", "data", "2025-01-01T00:00:00Z");

        assertEquals("TEST", msg.getType());
        assertEquals("data", msg.getPayload());
        assertEquals("2025-01-01T00:00:00Z", msg.getTimestamp());
    }

    @Test
    void defaultConstructor_createsEmptyMessage() {
        GameEventMessage msg = new GameEventMessage();

        assertNull(msg.getType());
        assertNull(msg.getPayload());
        assertNull(msg.getTimestamp());
    }
}
