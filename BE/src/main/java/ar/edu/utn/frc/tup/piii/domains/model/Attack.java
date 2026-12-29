package ar.edu.utn.frc.tup.piii.domains.model;

import lombok.*;

import java.util.HashMap;
import java.util.Map;

/**
 * AGENTS.md - Attack Class
 * Structural property exclusive to PokemonCard
 * Attributes: name, baseDamage, text, energyCost (Map)
 * Composed by PokemonCard (1 to N)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attack {
    private String name;
    private int baseDamage;
    private String text;
    @Builder.Default
    private Map<String, Integer> energyCost = new HashMap<>();
}
