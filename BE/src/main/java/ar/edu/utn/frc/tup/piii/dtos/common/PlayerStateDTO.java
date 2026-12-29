package ar.edu.utn.frc.tup.piii.dtos.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PlayerStateDTO {

    private String playerId;
    private String userId;
    private ActiveCardDTO activePokemon;
    private List<ActiveCardDTO> hand;
    private List<ActiveCardDTO> bench;
    private List<String> deckCardIds;
    private List<String> prizeCardIds;
    private List<String> discardPile;
    private int mulligansReceived;
}
