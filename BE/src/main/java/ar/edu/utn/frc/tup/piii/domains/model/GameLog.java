package ar.edu.utn.frc.tup.piii.domains.model;

import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder

public class GameLog {

    private Long id;
    private String gameId;
    private String playerId;
    private String opponentId;
    private String actionType;
    private TurnPhase phase;
    private String description;
    private Instant timestamp;
    private int turnNumber;
}