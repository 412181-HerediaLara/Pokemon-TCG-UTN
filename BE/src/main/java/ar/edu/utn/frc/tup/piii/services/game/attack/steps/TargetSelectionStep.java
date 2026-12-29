package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackStep;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(3)
public class TargetSelectionStep implements AttackStep {

    private AttackStep next;

    @Override
    public void setNext(AttackStep next) {
        this.next = next;
    }

    @Override
    public void execute(AttackContext context) {
        if (context.getAttackerActive() == null) {
            throw new InvalidMoveException("You have no Active Pokemon to attack with");
        }
        if (context.getDefenderActive() == null) {
            throw new InvalidMoveException("Opponent has no Active Pokemon to attack");
        }

        if (next != null) {
            next.execute(context);
        }
    }
}
