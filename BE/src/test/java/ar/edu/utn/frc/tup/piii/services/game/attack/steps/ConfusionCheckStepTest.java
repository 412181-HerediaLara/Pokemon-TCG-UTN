package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackStep;
import ar.edu.utn.frc.tup.piii.utils.constants.GameConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConfusionCheckStepTest {

    @Mock
    private AttackStep nextStep;

    @InjectMocks
    private ConfusionCheckStep step;

    private AttackContext context;
    private ActiveCardEntity attacker;

    @BeforeEach
    void setUp() {
        step.setNext(nextStep);

        attacker = new ActiveCardEntity();
        attacker.setDamageCounters(0);
        attacker.setStatusConditions(new ArrayList<>());

        context = AttackContext.builder()
                .attackerActive(attacker)
                .build();
    }

    @Test
    void delegatesToNextWhenNoStatusConditions() {
        attacker.setStatusConditions(null);

        step.execute(context);

        verify(nextStep).execute(context);
        assertEquals(0, attacker.getDamageCounters());
    }

    @Test
    void delegatesToNextWhenEmptyStatusConditions() {
        step.execute(context);

        verify(nextStep).execute(context);
        assertNull(context.getAbortReason());
    }

    @Test
    void doesNotCallNextWhenAsleep() {
        attacker.getStatusConditions().add(CardState.ASLEEP);

        step.execute(context);

        verify(nextStep, never()).execute(any());
        assertNotNull(context.getAbortReason());
        assertTrue(context.getAbortReason().contains("ASLEEP"));
    }

    @Test
    void doesNotCallNextWhenParalyzed() {
        attacker.getStatusConditions().add(CardState.PARALYZED);

        step.execute(context);

        verify(nextStep, never()).execute(any());
        assertNotNull(context.getAbortReason());
        assertTrue(context.getAbortReason().contains("PARALYZED"));
    }

    @Test
    void appliesSelfDamageAndDoesNotCallNextWhenConfusedTails() {
        attacker.getStatusConditions().add(CardState.CONFUSED);

        boolean foundTails = false;
        for (int i = 0; i < 50; i++) {
            attacker.setDamageCounters(0);
            context.setAbortReason(null);
            reset(nextStep);

            step.execute(context);

            if (context.getAbortReason() != null && context.getAbortReason().contains("Confusion")) {
                foundTails = true;
                assertEquals(GameConstants.CONFUSION_SELF_DAMAGE / GameConstants.DAMAGE_PER_COUNTER,
                        attacker.getDamageCounters());
                verify(nextStep, never()).execute(any());
                break;
            }
        }
        assertTrue(foundTails, "Should get at least one tails in 50 trials");
    }

    @Test
    void delegatesToNextWhenConfusedHeads() {
        attacker.getStatusConditions().add(CardState.CONFUSED);

        boolean foundHeads = false;
        for (int i = 0; i < 50; i++) {
            context.setAbortReason(null);
            attacker.setDamageCounters(0);
            reset(nextStep);

            step.execute(context);

            if (context.getAbortReason() == null) {
                foundHeads = true;
                verify(nextStep).execute(context);
                assertEquals(0, attacker.getDamageCounters());
                break;
            }
        }
        assertTrue(foundHeads, "Should get at least one heads in 50 trials");
    }

    @Test
    void delegatesToNextWhenOnlyBurnedOrPoisoned() {
        attacker.getStatusConditions().add(CardState.BURNED);
        attacker.getStatusConditions().add(CardState.POISONED);

        step.execute(context);

        verify(nextStep).execute(context);
    }

    @Test
    void asleepOverridesConfused() {
        attacker.getStatusConditions().add(CardState.ASLEEP);
        attacker.getStatusConditions().add(CardState.CONFUSED);

        step.execute(context);

        verify(nextStep, never()).execute(any());
        assertTrue(context.getAbortReason().contains("ASLEEP"));
        assertEquals(0, attacker.getDamageCounters());
    }
}
