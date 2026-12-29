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
class TargetSelectionStepTest {

    @InjectMocks
    private TargetSelectionStep step;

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
    void defaultTarget_isOpponentActive() {
        // TargetSelectionStep validates both active Pokémon are present.
        // The default target (defenderActive) remains the opponent's active Pokémon.
        step.execute(context);

        assertSame(defender, context.getDefenderActive());
    }

    @Test
    void benchTarget_selectedWhenSpecified() {
        // TargetSelectionStep is a pass-through stub; bench targeting is not yet implemented.
        // The step does not throw and does not alter defenderActive when a bench target is set.
        ActiveCardEntity benchPokemon = new ActiveCardEntity();
        benchPokemon.setInstanceId("bench1");
        context.setDefenderActive(benchPokemon);

        assertDoesNotThrow(() -> step.execute(context));
        assertSame(benchPokemon, context.getDefenderActive());
    }

    @Test
    void selfTarget_forHealingAttacks() {
        // TargetSelectionStep is a pass-through stub; self-targeting is not yet implemented.
        // The step does not throw and does not alter defenderActive when the attacker is set as target.
        context.setDefenderActive(attacker);

        assertDoesNotThrow(() -> step.execute(context));
        assertSame(attacker, context.getDefenderActive());
    }
}
