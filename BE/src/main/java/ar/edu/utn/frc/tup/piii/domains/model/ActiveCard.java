package ar.edu.utn.frc.tup.piii.domains.model;

import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.domains.enums.CardZone;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * SPEC-GAME-005, SPEC-GAME-006, SPEC-GAME-008
 * AGENTS.md - ActiveCard Class
 * Mutable wrapper of physical card instance on board
 * Tracks dynamic counters: instanceId, staticCardId, damageCounters, attachedEnergyCount, statusConditions
 * ID Relation: [ActiveCard] --(1 to 1)--> [Card] via staticCardId
 * Composed by PlayerState in three spatial zones: hand, bench, activePokemon
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ActiveCard {
    private String instanceId;

    private String staticCardId;

    private int damageCounters;

    private int attachedEnergyCount;

    private List<CardState> statusConditions;

    private CardZone zone;

    private String attachedToolId;

    public void applyDamage(int amount) {
        if (amount > 0) {
            this.damageCounters += amount / 10;
        }
    }

    public void heal(int amount) {
        if (amount > 0) {
            int countersToRemove = amount / 10;
            this.damageCounters = Math.max(0, this.damageCounters - countersToRemove);
        }
    }

    public void addDamageCounters(int counters) {
        this.damageCounters += counters;
    }

    public void applyCondition(CardState condition) {
        // ASLEEP, CONFUSED, PARALYZED son mutuamente excluyentes
        if (isExclusive(condition)) {
            statusConditions.removeIf(this::isExclusive);
        }
        if (!statusConditions.contains(condition)) {
            statusConditions.add(condition);
        }
    }

    public void removeCondition(CardState condition) {
        statusConditions.remove(condition);
    }

    public void clearAllConditions() {
        statusConditions.clear();
    }

    public boolean hasCondition(CardState condition) {
        return statusConditions.contains(condition);
    }

    private boolean isExclusive(CardState condition) {
        return condition == CardState.ASLEEP
                || condition == CardState.CONFUSED
                || condition == CardState.PARALYZED;
    }

}
