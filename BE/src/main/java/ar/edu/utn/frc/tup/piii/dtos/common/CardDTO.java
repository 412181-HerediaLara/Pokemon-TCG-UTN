package ar.edu.utn.frc.tup.piii.dtos.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * SPEC-PERSISTENCE-001
 * Data Transfer Object for Card hierarchy
 * Used in deck building and card catalog browsing
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CardDTO {

    private String id;
    private String name;
    private String supertype;
    private String rarity;

    private Integer hp;
    private List<String> types;
    private String stage;
    private String evolvesFrom;
    private Integer retreatCost;
    private List<AttackDTO> attacks;

    private String energyType;

    private String effectType;
    private String text;

    private List<String> weaknesses;
    private List<String> resistances;
}
