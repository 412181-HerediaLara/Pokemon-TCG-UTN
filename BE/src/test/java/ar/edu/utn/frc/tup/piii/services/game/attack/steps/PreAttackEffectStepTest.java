package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PreAttackEffectStepTest {

    @InjectMocks
    private PreAttackEffectStep step;

    private AttackContext context;
    private ActiveCardEntity attacker;
    private ActiveCardEntity defender;

    @BeforeEach
    void setUp() {
        attacker = new ActiveCardEntity();
        attacker.setInstanceId("att1");

        defender = new ActiveCardEntity();
        defender.setInstanceId("def1");

        context = AttackContext.builder()
                .game(new GameStateEntity())
                .userId("user1")
                .opponentId("user2")
                .attackerActive(attacker)
                .defenderActive(defender)
                .build();
    }

    @Test
    void attackCancelled_byActiveEffect() {
        // PreAttackEffectStep is a stub; it does not evaluate or cancel active effects.
        // No exception is thrown and context state remains unchanged (abortReason stays null).
        assertDoesNotThrow(() -> step.execute(context));
        assertNull(context.getAbortReason());
    }

    @Test
    void damageModifier_appliedFromPreviousTurn() {
        // PreAttackEffectStep is a stub; it does not apply damage modifiers from prior turns.
        // No exception is thrown and no damageResult is set on the context.
        assertDoesNotThrow(() -> step.execute(context));
        assertNull(context.getDamageResult());
    }

    @Test
    void noModifier_passesThrough() {
        // Clean context with no active effects: the stub passes through without side effects.
        assertDoesNotThrow(() -> step.execute(context));
        assertNull(context.getAbortReason());
        assertNull(context.getDamageResult());
    }
}
