package ar.edu.utn.frc.tup.piii.domains.model;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PlayerState {

    @NotNull
    private String playerId;
    @NotNull
    private String userId;

    //Zone Open
     private ActiveCard activePokemon;
    private List<ActiveCard> bench;
    private List<ActiveCard> hand;

    //Zone Closed
    private List<String> deckCardIds;
    private List<String> prizeCardIds;
    private List<String> discardPile;


}
