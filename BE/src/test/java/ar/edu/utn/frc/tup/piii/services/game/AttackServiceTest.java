package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackPipeline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttackServiceTest {

    @Mock
    private AttackPipeline attackPipeline;

    private AttackService attackService;

    private GameStateEntity game;

    @BeforeEach
    void setUp() {
        attackService = new AttackService(attackPipeline);

        game = new GameStateEntity();
        game.setGameId("game-1");
    }

    @Test
    void executeAttack_delegatesToPipeline() {
        GameStateDTO expected = new GameStateDTO();
        when(attackPipeline.executeFull(game, "player1", 0)).thenReturn(expected);

        GameStateDTO result = attackService.executeAttack(game, "player1", 0);

        assertSame(expected, result);
        verify(attackPipeline).executeFull(game, "player1", 0);
    }

    @Test
    void executeAttack_differentAttackIndex() {
        attackService.executeAttack(game, "player2", 2);

        verify(attackPipeline).executeFull(game, "player2", 2);
    }
}
