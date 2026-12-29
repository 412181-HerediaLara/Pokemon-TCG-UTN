package ar.edu.utn.frc.tup.piii.domains.model;

import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import jakarta.validation.constraints.NotNull;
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
public class GameState {

    @NotNull
    private String gameId;
    private GamePhase phase;
    private TurnPhase turnPhase;
    private String turnPlayerId;
    private Instant turnExpiresAt;
    private Map<String, PlayerState> players;

    public PlayerState getPlayerById(String playerId) {
        return players.get(playerId);
    }

    public PlayerState getOpponentOf(String playerId) {
        for (PlayerState p : players.values()) {
            if (!p.getPlayerId().equals(playerId)) {
                return p;
            }
        }
        return null;
    }
}
