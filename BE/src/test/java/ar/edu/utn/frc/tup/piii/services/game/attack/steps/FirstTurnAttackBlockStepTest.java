package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackStep;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FirstTurnAttackBlockStepTest {

    @Mock
    private PlayerStateJpaRepository playerRepository;

    @Mock
    private AttackStep nextStep;

    @InjectMocks
    private FirstTurnAttackBlockStep step;

    private AttackContext context;
    private PlayerStateEntity attackerState;

    @BeforeEach
    void setUp() {
        step.setNext(nextStep);

        attackerState = new PlayerStateEntity();
        attackerState.setPlayerId("user1");
        attackerState.setFirstTurnPlayed(true);

        context = AttackContext.builder()
                .userId("user1")
                .build();

        lenient().when(playerRepository.findById("user1"))
                .thenReturn(Optional.of(attackerState));
    }

    @Test
    void blocksAttackWhenFirstTurnNotPlayed() {
        attackerState.setFirstTurnPlayed(false);

        step.execute(context);

        assertNotNull(context.getAbortReason());
        assertEquals("Cannot attack on your first turn", context.getAbortReason());
        verify(nextStep, never()).execute(any());
    }

    @Test
    void allowsAttackWhenFirstTurnPlayed() {
        step.execute(context);

        assertNull(context.getAbortReason());
        verify(nextStep).execute(context);
    }

    @Test
    void delegatesToNextWhenNoNextSet() {
        step.setNext(null);

        step.execute(context);

        assertNull(context.getAbortReason());
    }
}
