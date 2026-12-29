package ar.edu.utn.frc.tup.piii.dtos.common;

import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LobbyRoomDTO {
    private String gameId;
    private String matchCode;
    private String hostId;
    private String player2Id;
    private GamePhase phase;
    private String player1Username;
    private String player2Username;
}
