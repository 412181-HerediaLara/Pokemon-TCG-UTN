package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackStep;
import ar.edu.utn.frc.tup.piii.services.validation.MoveValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnergyValidationStepTest {

    @Mock
    private MoveValidator moveValidator;

    @Mock
    private AttackStep nextStep;

    @InjectMocks
    private EnergyValidationStep step;

    private AttackContext context;
    private ActiveCardEntity attacker;
    private AttackEntity attack;

    @BeforeEach
    void setUp() {
        step.setNext(nextStep);

        attacker = new ActiveCardEntity();
        attacker.setAttachedEnergyCount(3);

        attack = new AttackEntity();
        attack.setName("Thunderbolt");
        attack.setBaseDamage(40);
        attack.setEnergyCost(Map.of("LIGHTNING", 2, "COLORLESS", 1));

        context = AttackContext.builder()
                .attackerActive(attacker)
                .attack(attack)
                .build();
    }

    @Test
    void delegatesToNextWhenEnergyIsSufficient() {
        step.execute(context);

        verify(moveValidator).validateAttack(attacker, 3);
        verify(nextStep).execute(context);
    }

    @Test
    void delegatesToNextWhenAttackHasNullCost() {
        attack.setEnergyCost(null);

        step.execute(context);

        verify(moveValidator, never()).validateAttack(any(), anyInt());
        verify(nextStep).execute(context);
    }

    @Test
    void delegatesToNextWhenAttackIsNull() {
        context.setAttack(null);

        step.execute(context);

        verify(moveValidator, never()).validateAttack(any(), anyInt());
        verify(nextStep).execute(context);
    }

    @Test
    void doesNotCallNextWhenValidationFails() {
        doThrow(new InvalidMoveException("Insufficient energy"))
                .when(moveValidator).validateAttack(any(), anyInt());

        assertThrows(InvalidMoveException.class, () -> step.execute(context));

        verify(nextStep, never()).execute(any());
    }

    @Test
    void delegatesToNextWhenNoNextSet() {
        step.setNext(null);

        step.execute(context);

        verify(moveValidator).validateAttack(attacker, 3);
    }
}
