package ar.edu.utn.frc.tup.piii.domains.model;

import ar.edu.utn.frc.tup.piii.domains.enums.SuperType;
import ar.edu.utn.frc.tup.piii.domains.enums.TrainerEffectType;
import lombok.*;

/**
 * AGENTS.md - TrainerCard extends Card
 * Attributes: effectType (ITEM, SUPPORTER, STADIUM), text
 * GAME_SPEC.md - Jugar Carta Trainer (Strategy)
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrainerCard extends Card {
    @Override
    public SuperType getCategory() {
        return SuperType.TRAINER;
    }
    private TrainerEffectType effectType;
    private String text;
}
