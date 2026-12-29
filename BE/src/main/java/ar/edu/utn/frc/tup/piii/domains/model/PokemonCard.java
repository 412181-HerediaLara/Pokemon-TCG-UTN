package ar.edu.utn.frc.tup.piii.domains.model;

import ar.edu.utn.frc.tup.piii.domains.enums.SuperType;
import lombok.*;

import java.util.List;

/**
 * AGENTS.md - PokemonCard extends Card
 * Attributes: hp, pokemonType, stage, attacks, retreatCost
 * Composition: [PokemonCard] *--(1 to N)--> [Attack]
 */
@Data
@ToString(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class PokemonCard extends Card {
    private int hp;
    private List<String> types;
    private String stage;
    private String evolvesFrom;
    private List<Attack> attacks;
    private List<String> retreatCost;
    private int convertedRetreatCost;
    private List<String> weaknesses;
    private List<String> resistances;

    @Override
    public SuperType getCategory() {
        return SuperType.POKEMON;
    }
}
