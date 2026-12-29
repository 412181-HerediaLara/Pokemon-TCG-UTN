package ar.edu.utn.frc.tup.piii.domains.entities;

import ar.edu.utn.frc.tup.piii.domains.enums.EnergyType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * AGENTS.md - EnergyCard extends Card
 * Attributes: energyType (WATER, FIRE, LIGHTNING, COLORLESS, etc.)
 * GAME_SPEC.md REGLA-01 - Energy cards exempt from copy limit
 */
@Getter
@Setter
@ToString(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Entity
@DiscriminatorValue("ENERGY")
public class EnergyCardEntity extends CardEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "energy_type")
    private EnergyType energyType;
}
