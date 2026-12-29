package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackStep;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(0)
public class FirstTurnAttackBlockStep implements AttackStep {

    private final PlayerStateJpaRepository playerRepository;
    private AttackStep next;

    public FirstTurnAttackBlockStep(PlayerStateJpaRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    @Override
    public void setNext(AttackStep next) {
        this.next = next;
    }

    @Override
    public void execute(AttackContext context) {
        PlayerStateEntity attackerState = playerRepository.findById(context.getUserId())
                .orElseThrow(() -> new InvalidMoveException(
                        "Attacker state not found: " + context.getUserId()));

        if (!attackerState.isFirstTurnPlayed()) {
            context.setAbortReason("Cannot attack on your first turn");
            return;
        }

        if (next != null) {
            next.execute(context);
        }
    }
}
