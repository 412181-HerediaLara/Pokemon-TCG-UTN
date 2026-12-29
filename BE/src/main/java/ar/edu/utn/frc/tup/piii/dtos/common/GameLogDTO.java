package ar.edu.utn.frc.tup.piii.dtos.common;

import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameLogDTO {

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