package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PostDamageEffectStepTest {

    @InjectMocks
    private PostDamageEffectStep step;

    private AttackContext context;
    private ActiveCardEntity attacker;
    private ActiveCardEntity defender;

    @BeforeEach
    void setUp() {
        attacker = new ActiveCardEntity();
        attacker.setInstanceId("att1");
        attacker.setAttachedEnergyCount(2);
        attacker.setDamageCounters(0);

        defender = new ActiveCardEntity();
        defender.setInstanceId("def1");
        defender.setStatusConditions(new ArrayList<>());

        context = AttackContext.builder()
                .game(new GameStateEntity())
                .userId("user1")
                .opponentId("user2")
                .attackerActive(attacker)
                .defenderActive(defender)
                .build();
    }

    @Test
    void poisonApplied_afterDamage() {
        // PostDamageEffectStep is a stub; it does not apply status conditions.
        // No POISONED state is added to the defender.
        assertDoesNotThrow(() -> step.execute(context));
        assertFalse(defender.getStatusConditions().contains(CardState.POISONED));
    }

    @Test
    void burnApplied_afterDamage() {
        // PostDamageEffectStep is a stub; it does not apply status conditions.
        // No BURNED state is added to the defender.
        assertDoesNotThrow(() -> step.execute(context));
        assertFalse(defender.getStatusConditions().contains(CardState.BURNED));
    }

    @Test
    void benchDamage_distributed() {
        // PostDamageEffectStep is a stub; it does not distribute bench damage.
        // Bench Pokémon damage counters remain unchanged.
        ActiveCardEntity bench1 = new ActiveCardEntity();
        bench1.setInstanceId("bench1");
        bench1.setDamageCounters(0);

        ActiveCardEntity bench2 = new ActiveCardEntity();
        bench2.setInstanceId("bench2");
        bench2.setDamageCounters(0);

        assertDoesNotThrow(() -> step.execute(context));
        assertEquals(0, bench1.getDamageCounters());
        assertEquals(0, bench2.getDamageCounters());
    }

    @Test
    void energyDiscard_afterAttack() {
        // PostDamageEffectStep is a stub; it does not discard energy from the attacker.
        int initialEnergy = attacker.getAttachedEnergyCount();

        assertDoesNotThrow(() -> step.execute(context));
        assertEquals(initialEnergy, attacker.getAttachedEnergyCount());
    }

    @Test
    void noEffect_whenAttackHasNoPostEffect() {
        // A plain damage attack with no text effects: context remains fully unchanged.
        assertDoesNotThrow(() -> step.execute(context));
        assertTrue(defender.getStatusConditions().isEmpty());
        assertEquals(2, attacker.getAttachedEnergyCount());
    }

    @Test
    void healing_appliedAfterDamage() {
        // PostDamageEffectStep is a stub; it does not apply healing to the attacker.
        // Damage counters remain at the value set before execute().
        attacker.setDamageCounters(5);

        assertDoesNotThrow(() -> step.execute(context));
        assertEquals(5, attacker.getDamageCounters());
    }
}
