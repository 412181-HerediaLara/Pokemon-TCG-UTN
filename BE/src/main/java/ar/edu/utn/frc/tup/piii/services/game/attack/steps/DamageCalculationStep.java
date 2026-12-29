package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.domains.model.DamageResult;
import ar.edu.utn.frc.tup.piii.services.game.DamageCalculationService;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackStep;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(5)
public class DamageCalculationStep implements AttackStep {

    private final DamageCalculationService damageCalculationService;
    private AttackStep next;

    public DamageCalculationStep(DamageCalculationService damageCalculationService) {
        this.damageCalculationService = damageCalculationService;
    }

    @Override
    public void setNext(AttackStep next) {
        this.next = next;
    }

    @Override
    public void execute(AttackContext context) {
        DamageResult damageResult = damageCalculationService.calculateDamage(
                context.getAttackerActive(),
                context.getDefenderActive(),
                context.getAttack());
        context.setDamageResult(damageResult);

        if (next != null) {
            next.execute(context);
        }
    }
}
