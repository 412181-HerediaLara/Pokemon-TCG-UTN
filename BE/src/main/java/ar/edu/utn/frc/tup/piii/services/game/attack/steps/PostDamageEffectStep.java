package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackStep;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(6)
public class PostDamageEffectStep implements AttackStep {

    private AttackStep next;

    @Override
    public void setNext(AttackStep next) {
        this.next = next;
    }

    @Override
    public void execute(AttackContext context) {
        if (next != null) {
            next.execute(context);
        }
    }
}
