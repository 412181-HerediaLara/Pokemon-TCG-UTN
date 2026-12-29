package ar.edu.utn.frc.tup.piii.domains.entities;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Transient;
import lombok.*;

import java.util.HashMap;
import java.util.Map;

/**
 * AGENTS.md - Attack Embeddable
 * Structural property exclusive to PokemonCardEntity
 * Attributes: name, baseDamage, text, energyCost
 * Composed by PokemonCardEntity (1 to N) via ElementCollection
 *
 * NOTE: energyCost is stored as a JSON string to avoid Hibernate
 * CollectionJavaType.hashCode unsupported operation on Map types.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class AttackEntity {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Column(nullable = false)
    private String name;

    private int baseDamage;

    @Column(columnDefinition = "TEXT")
    private String text;

    @Column(name = "energy_cost", columnDefinition = "TEXT")
    private String energyCostJson = "{}";

    @Transient
    public Map<String, Integer> getEnergyCost() {
        if (energyCostJson == null || energyCostJson.isBlank()) {
            return new HashMap<>();
        }
        try {
            return MAPPER.readValue(energyCostJson, new TypeReference<Map<String, Integer>>() {});
        } catch (JsonProcessingException e) {
            return new HashMap<>();
        }
    }

    @Transient
    public void setEnergyCost(Map<String, Integer> energyCost) {
        try {
            this.energyCostJson = MAPPER.writeValueAsString(energyCost != null ? energyCost : new HashMap<>());
        } catch (JsonProcessingException e) {
            this.energyCostJson = "{}";
        }
    }
}
