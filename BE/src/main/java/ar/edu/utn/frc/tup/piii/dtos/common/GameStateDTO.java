package ar.edu.utn.frc.tup.piii.dtos.common;

import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GameStateDTO {

    private String gameId;
    private String matchCode;
    private GamePhase phase;
    private TurnPhase turnPhase;
    private String turnPlayerId;
    private Instant turnExpiresAt;
    private String player1DeckId;
    private String player2DeckId;
    private Map<String, PlayerStateDTO> players;
    private ActiveCardDTO stadium;
}
