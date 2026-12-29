package ar.edu.utn.frc.tup.piii.domains.model;

import ar.edu.utn.frc.tup.piii.domains.enums.SuperType;
import lombok.*;

/**
 * AGENTS.md - Card Abstract Class
 * Immutable template from external pokemontcg.io API
 * Cached in Caffeine Cache (12h TTL)
 * Base for PokemonCard, TrainerCard, EnergyCard
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public abstract class Card {
    private String id;
    private String name;
    private SuperType supertype;
    private String rarity;
    public abstract SuperType getCategory();
}
