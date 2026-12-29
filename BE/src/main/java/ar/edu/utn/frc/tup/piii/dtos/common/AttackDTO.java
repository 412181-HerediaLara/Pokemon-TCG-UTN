package ar.edu.utn.frc.tup.piii.dtos.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * SPEC-PERSISTENCE-001
 * Data Transfer Object for Attack
 * Contains: name, baseDamage, text, energyCost (Map)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttackDTO {

    private String name;
    private int baseDamage;
    private String text;
    @Builder.Default
    private Map<String, Integer> energyCost = new HashMap<>();
}
