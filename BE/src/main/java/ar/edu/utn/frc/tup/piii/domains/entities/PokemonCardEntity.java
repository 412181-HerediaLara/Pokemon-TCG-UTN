package ar.edu.utn.frc.tup.piii.domains.entities;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

/**
 * AGENTS.md - PokemonCard extends Card
 * Attributes: hp, pokemonType, stage, attacks, retreatCost
 * Composition: [PokemonCard] *--(1 to N)--> [Attack]
 */
@Entity
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@ToString(callSuper = true)
@DiscriminatorValue("POKEMON")
public class PokemonCardEntity extends CardEntity {
    private int hp;

    @ElementCollection
    @CollectionTable(
            name = "pokemon_card_types",
            joinColumns = @JoinColumn(name = "card_id")
    )
    private List<String> types;

    private String stage;

    @Column(name = "evolves_from")
    private String evolvesFrom;

    @ElementCollection
    @CollectionTable(
            name = "pokemon_card_attacks",
            joinColumns = @JoinColumn(name = "card_id")
    )
    private List<AttackEntity> attacks;

    @ElementCollection
    @CollectionTable(
            name = "pokemon_card_retreat_cost",
            joinColumns = @JoinColumn(name = "card_id")
    )
    private List<String> retreatCost;

    @Column(name = "converted_retreat_cost")
    private int convertedRetreatCost;

    @ElementCollection
    @CollectionTable(
            name = "pokemon_card_weaknesses",
            joinColumns = @JoinColumn(name = "card_id")
    )
    private List<String> weaknesses;

    @ElementCollection
    @CollectionTable(
            name = "pokemon_card_resistances",
            joinColumns = @JoinColumn(name = "card_id")
    )
    private List<String> resistances;
}
