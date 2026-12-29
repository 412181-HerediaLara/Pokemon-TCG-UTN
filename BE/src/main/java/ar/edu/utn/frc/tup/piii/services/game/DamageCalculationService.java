package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.domains.model.DamageResult;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import ar.edu.utn.frc.tup.piii.services.game.damage.DamageModifier;
import ar.edu.utn.frc.tup.piii.utils.constants.GameConstants;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class DamageCalculationService {

    private final CardService cardService;
    private final List<DamageModifier> attackerModifiers;
    private final List<DamageModifier> defenderModifiers;

    public DamageCalculationService(CardService cardService) {
        this.cardService = cardService;
        this.attackerModifiers = new ArrayList<>();
        this.defenderModifiers = new ArrayList<>();
    }

    public DamageResult calculateDamage(ActiveCardEntity attacker, ActiveCardEntity defender,
                                        AttackEntity attack) {
        Objects.requireNonNull(attacker, "attacker");
        Objects.requireNonNull(defender, "defender");
        Objects.requireNonNull(attack, "attack");

        int damage = attack.getBaseDamage();

        int attackerModTotal = 0;
        for (DamageModifier mod : attackerModifiers) {
            int before = damage;
            damage = mod.modify(damage, attacker, defender, attack);
            attackerModTotal += (damage - before);
        }

        int weaknessMultiplier = resolveWeakness(attacker, defender);
        int weaknessEffect = damage * (weaknessMultiplier - 1);
        damage = damage * weaknessMultiplier;

        int resistanceReduction = resolveResistance(attacker, defender);
        damage = Math.max(0, damage - resistanceReduction);

        int defenderModTotal = 0;
        for (DamageModifier mod : defenderModifiers) {
            int before = damage;
            damage = mod.modify(damage, attacker, defender, attack);
            defenderModTotal += Math.max(0, before - damage);
        }

        damage = Math.max(0, damage);
        int damageCounters = damage / GameConstants.DAMAGE_PER_COUNTER;

        return DamageResult.builder()
                .baseDamage(attack.getBaseDamage())
                .attackerModifier(attackerModTotal)
                .weaknessModifier(weaknessEffect)
                .resistanceModifier(resistanceReduction)
                .defenderModifier(defenderModTotal)
                .finalDamage(damage)
                .damageCounters(damageCounters)
                .appliedConditions(List.of())
                .attackerDiscardEnergy(false)
                .benchDamage(0)
                .build();
    }

    int resolveWeakness(ActiveCardEntity attacker, ActiveCardEntity defender) {
        var attackerCardOpt = cardService.getCardById(attacker.getStaticCardId());
        var defenderCardOpt = cardService.getCardById(defender.getStaticCardId());

        String attackerType = attackerCardOpt
                .map(c -> c.getTypes() != null && !c.getTypes().isEmpty()
                        ? c.getTypes().get(0) : null)
                .orElse(null);
        if (attackerType == null) {
            return 1;
        }

        List<String> defenderWeaknesses = defenderCardOpt
                .map(c -> c.getWeaknesses() != null ? c.getWeaknesses() : List.<String>of())
                .orElse(List.of());

        for (String weakness : defenderWeaknesses) {
            String[] parts = weakness.split(":");
            if (parts.length >= 1 && parts[0].equalsIgnoreCase(attackerType)) {
                return 2;
            }
        }
        return 1;
    }

    int resolveResistance(ActiveCardEntity attacker, ActiveCardEntity defender) {
        var attackerCardOpt = cardService.getCardById(attacker.getStaticCardId());
        var defenderCardOpt = cardService.getCardById(defender.getStaticCardId());

        String attackerType = attackerCardOpt
                .map(c -> c.getTypes() != null && !c.getTypes().isEmpty()
                        ? c.getTypes().get(0) : null)
                .orElse(null);
        if (attackerType == null) {
            return 0;
        }

        List<String> defenderResistances = defenderCardOpt
                .map(c -> c.getResistances() != null ? c.getResistances() : List.<String>of())
                .orElse(List.of());

        if (defenderResistances.isEmpty()) {
            return 0;
        }

        for (String res : defenderResistances) {
            String[] parts = res.split(":");
            if (parts.length == 2 && parts[0].equalsIgnoreCase(attackerType)) {
                try {
                    return Math.abs(Integer.parseInt(parts[1].replace("+", "").replace("-", "").trim()));
                } catch (NumberFormatException e) {
                    return 20;
                }
            }
        }
        return 0;
    }

    void setAttackerModifiers(List<DamageModifier> modifiers) {
        this.attackerModifiers.clear();
        this.attackerModifiers.addAll(modifiers);
    }

    void setDefenderModifiers(List<DamageModifier> modifiers) {
        this.defenderModifiers.clear();
        this.defenderModifiers.addAll(modifiers);
    }
}
