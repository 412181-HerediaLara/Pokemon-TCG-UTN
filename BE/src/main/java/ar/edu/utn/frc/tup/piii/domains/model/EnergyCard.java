package ar.edu.utn.frc.tup.piii.domains.model;

import ar.edu.utn.frc.tup.piii.domains.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.domains.enums.SuperType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * AGENTS.md - EnergyCard extends Card
 * Attributes: energyType (WATER, FIRE, LIGHTNING, COLORLESS, etc.)
 * GAME_SPEC.md REGLA-01 - Energy cards exempt from copy limit
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class EnergyCard extends Card {
    @Override
    public SuperType getCategory() {
        return SuperType.ENERGY;
    }
    private EnergyType energyType;
}
