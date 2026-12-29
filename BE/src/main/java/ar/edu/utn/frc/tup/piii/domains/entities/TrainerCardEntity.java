package ar.edu.utn.frc.tup.piii.domains.entities;

import ar.edu.utn.frc.tup.piii.domains.enums.TrainerEffectType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
/**
 * AGENTS.md - TrainerCard extends Card
 * Attributes: effectType (ITEM, SUPPORTER, STADIUM), text
 * GAME_SPEC.md - Jugar Carta Trainer (Strategy)
 */
@Getter
@Setter
@ToString(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Entity
@DiscriminatorValue("TRAINER")
public class TrainerCardEntity extends CardEntity {
    @Enumerated(EnumType.STRING)
    @Column(name ="effect_type")
    private TrainerEffectType effectType;
    @Column(name = "text", columnDefinition = "TEXT")
    private String text;
}
