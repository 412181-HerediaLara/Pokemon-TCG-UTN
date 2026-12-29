package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackStep;
import ar.edu.utn.frc.tup.piii.utils.constants.GameConstants;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;

@Component
@Order(2)
public class ConfusionCheckStep implements AttackStep {

    private final Random random = new Random();
    private AttackStep next;

    @Override
    public void setNext(AttackStep next) {
        this.next = next;
    }

    @Override
    public void execute(AttackContext context) {
        ActiveCardEntity attacker = context.getAttackerActive();
        List<CardState> status = attacker.getStatusConditions();

        if (status == null || status.isEmpty()) {
            if (next != null) {
                next.execute(context);
            }
            return;
        }

        if (status.contains(CardState.ASLEEP) || status.contains(CardState.PARALYZED)) {
            context.setAbortReason("Attack blocked by " + status);
            return;
        }

        if (status.contains(CardState.CONFUSED) && !random.nextBoolean()) {
            int selfDamageCounters = GameConstants.CONFUSION_SELF_DAMAGE / GameConstants.DAMAGE_PER_COUNTER;
            attacker.setDamageCounters(attacker.getDamageCounters() + selfDamageCounters);
            context.setAbortReason("Confusion self-damage: " + GameConstants.CONFUSION_SELF_DAMAGE);
            return;
        }

        if (next != null) {
            next.execute(context);
        }
    }
}
