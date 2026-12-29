package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.domains.model.DamageResult;
import ar.edu.utn.frc.tup.piii.services.game.DamageCalculationService;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackStep;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DamageCalculationStepTest {

    @Mock
    private DamageCalculationService damageCalculationService;

    @Mock
    private AttackStep nextStep;

    @InjectMocks
    private DamageCalculationStep step;

    private AttackContext context;
    private ActiveCardEntity attacker;
    private ActiveCardEntity defender;
    private AttackEntity attack;
    private DamageResult damageResult;

    @BeforeEach
    void setUp() {
        step.setNext(nextStep);

        attacker = new ActiveCardEntity();
        attacker.setStaticCardId("pikachu-1");
        attacker.setAttachedEnergyCount(3);

        defender = new ActiveCardEntity();
        defender.setStaticCardId("squirtle-1");

        attack = new AttackEntity();
        attack.setName("Thunderbolt");
        attack.setBaseDamage(40);

        damageResult = DamageResult.builder()
                .baseDamage(40)
                .weaknessModifier(0)
                .resistanceModifier(0)
                .finalDamage(40)
                .damageCounters(4)
                .attackerModifier(0)
                .defenderModifier(0)
                .appliedConditions(List.of())
                .attackerDiscardEnergy(false)
                .benchDamage(0)
                .build();

        context = AttackContext.builder()
                .attackerActive(attacker)
                .defenderActive(defender)
                .attack(attack)
                .build();
    }

    @Test
    void calculatesDamageAndDelegatesToNext() {
        when(damageCalculationService.calculateDamage(attacker, defender, attack))
                .thenReturn(damageResult);

        step.execute(context);

        assertSame(damageResult, context.getDamageResult());
        assertEquals(40, context.getDamageResult().getBaseDamage());
        assertEquals(4, context.getDamageResult().getDamageCounters());
        verify(nextStep).execute(context);
    }

    @Test
    void calculatesZeroDamageAndDelegatesToNext() {
        DamageResult zeroResult = DamageResult.builder()
                .baseDamage(0).damageCounters(0).finalDamage(0).build();
        when(damageCalculationService.calculateDamage(attacker, defender, attack))
                .thenReturn(zeroResult);

        step.execute(context);

        assertEquals(0, context.getDamageResult().getDamageCounters());
        verify(nextStep).execute(context);
    }

    @Test
    void calculatesWeaknessAndDelegatesToNext() {
        DamageResult weakResult = DamageResult.builder()
                .baseDamage(40).weaknessModifier(100)
                .finalDamage(80).damageCounters(8).build();
        when(damageCalculationService.calculateDamage(attacker, defender, attack))
                .thenReturn(weakResult);

        step.execute(context);

        assertEquals(8, context.getDamageResult().getDamageCounters());
        assertEquals(100, context.getDamageResult().getWeaknessModifier());
        verify(nextStep).execute(context);
    }
}
