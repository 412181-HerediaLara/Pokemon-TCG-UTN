package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.domains.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackStep;
import ar.edu.utn.frc.tup.piii.services.validation.MoveValidator;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Order(1)
public class EnergyValidationStep implements AttackStep {

    private final MoveValidator moveValidator;
    private AttackStep next;

    public EnergyValidationStep(MoveValidator moveValidator) {
        this.moveValidator = moveValidator;
    }

    @Override
    public void setNext(AttackStep next) {
        this.next = next;
    }

    @Override
    public void execute(AttackContext context) {
        AttackEntity attack = context.getAttack();
        Map<String, Integer> energyCost = attack != null ? attack.getEnergyCost() : null;
        if (attack == null || energyCost == null || energyCost.isEmpty()) {
            if (next != null) {
                next.execute(context);
            }
            return;
        }

        int totalRequired = energyCost.values().stream()
                .mapToInt(Integer::intValue)
                .sum();

        moveValidator.validateAttack(context.getAttackerActive(), totalRequired);

        if (next != null) {
            next.execute(context);
        }
    }
}
