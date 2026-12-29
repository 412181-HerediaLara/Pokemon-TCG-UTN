package ar.edu.utn.frc.tup.piii.services.game;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GameRecoveryServiceTest {

    // TODO: @Mock all dependencies (GameJpaRepository, PlayerStateJpaRepository, GameBroadcastManager, FogOfWarFilter, GenericMapper, etc.)
    // TODO: @InjectMocks GameRecoveryService gameRecoveryService;

    // TODO: @BeforeEach setUp() — stub gameRepository.findById("game-1") to return a GameStateEntity
    //   with player1Id="p1", player2Id="p2", phase=ACTIVE_PLAY

    @Test
    void recover_rebuildsGameStateFromDB() {
        // TODO: stub playerRepository.findById("p1") and findById("p2") to return PlayerStateEntity
        // TODO: stub genericMapper to map GameStateEntity to GameStateDTO
        // TODO: call gameRecoveryService.recover("game-1") or recoverForPlayer("game-1", "p1")
        // TODO: assert the returned GameStateDTO has gameId="game-1"
        // TODO: assert the DTO does NOT include the opponent's hand (fog of war)
    }

    @Test
    void recover_gameNotFound_throwsException() {
        // TODO: stub gameRepository.findById("missing") to return Optional.empty()
        // TODO: assert assertThrows(...) when calling recover("missing")
    }

    @Test
    void recover_sendsStateToBothPlayers() {
        // TODO: stub all required dependencies
        // TODO: call the recovery method (or the reconnect flow)
        // TODO: verify broadcastManager.broadcastWithFog() was called for both player1 and player2 sessions
    }

    @Test
    void recover_finishedGame_doesNotBroadcast() {
        // TODO: stub game with phase=FINISHED
        // TODO: call recovery
        // TODO: verify broadcastManager was NOT called (no need to recover a finished game)
    }
}
