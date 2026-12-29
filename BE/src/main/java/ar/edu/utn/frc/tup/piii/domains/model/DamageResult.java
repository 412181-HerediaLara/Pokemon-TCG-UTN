package ar.edu.utn.frc.tup.piii.domains.model;

import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class DamageResult {

    private final int baseDamage;           // daño base parseado del ataque
    private final int attackerModifier;     // modificadores sobre el atacante
    private final int weaknessModifier;     // valor sumado por debilidad (×2)
    private final int resistanceModifier;   // valor restado por resistencia (-20)
    private final int defenderModifier;     // modificadores sobre el defensor
    private final int finalDamage;          // daño total resultante
    private final int damageCounters;       // finalDamage / 10

    // efectos posteriores al daño — RF-01c paso 7
    private final List<CardState> appliedConditions;
    private final boolean attackerDiscardEnergy;
    private final int benchDamage;
}
