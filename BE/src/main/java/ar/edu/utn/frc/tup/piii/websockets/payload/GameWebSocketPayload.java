package ar.edu.utn.frc.tup.piii.websockets.payload;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Generic payload for in-game WebSocket actions.
 * Each action type uses the subset of fields it needs.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameWebSocketPayload {
    @NotBlank
    private String gameId;
    @NotBlank
    private String userId;
    private String cardId;
    private String targetInstanceId;
    private String actionType;
    private Integer attackIndex;
    private String benchTargetInstanceId;
    private String benchInstanceId;
}
