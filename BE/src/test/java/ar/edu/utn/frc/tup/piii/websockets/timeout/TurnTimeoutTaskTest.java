package ar.edu.utn.frc.tup.piii.websockets.timeout;

import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.services.game.GameService;
import ar.edu.utn.frc.tup.piii.services.game.TurnService;
import ar.edu.utn.frc.tup.piii.websockets.broadcast.GameBroadcastManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TurnTimeoutTaskTest {

    @Mock
    private GameJpaRepository gameRepository;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Mock
    private GameBroadcastManager broadcastManager;

    @Mock
    private GameService gameService;

    @Mock
    private TurnService turnService;

    @InjectMocks
    private TurnTimeoutTask turnTimeoutTask;

    private GameStateEntity expiredGame;
    private GameStateEntity activeGame;

    @BeforeEach
    void setUp() {
        expiredGame = new GameStateEntity();
        expiredGame.setGameId("game1");
        expiredGame.setPhase(GamePhase.ACTIVE_PLAY);
        expiredGame.setTurnPhase(TurnPhase.MAIN_ACTION);
        expiredGame.setTurnPlayerId("user1");
        expiredGame.setTurnExpiresAt(Instant.now().minusSeconds(30));

        activeGame = new GameStateEntity();
        activeGame.setGameId("game2");
        activeGame.setPhase(GamePhase.ACTIVE_PLAY);
        activeGame.setTurnPhase(TurnPhase.ATTACK_EXECUTION);
        activeGame.setTurnPlayerId("user2");
        activeGame.setTurnExpiresAt(Instant.now().plusSeconds(30));

        GameStateDTO mockState = GameStateDTO.builder()
                .gameId("game1")
                .phase(GamePhase.ACTIVE_PLAY)
                .players(Map.of())
                .build();
        when(gameService.getGameState("game1")).thenReturn(mockState);
    }

    @Test
    void checkTimeouts_noExpiredGames_doesNothing() {
        when(gameRepository.findByPhase(GamePhase.ACTIVE_PLAY)).thenReturn(List.of());

        turnTimeoutTask.checkTimeouts();

        verify(gameRepository, never()).save(any());
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void checkTimeouts_mainActionExpired_delegatesToTurnService() {
        when(gameRepository.findByPhase(GamePhase.ACTIVE_PLAY)).thenReturn(List.of(expiredGame));

        turnTimeoutTask.checkTimeouts();

        verify(turnService).handleTimeout(expiredGame);
    }

    @Test
    void checkTimeouts_mainActionExpired_sendsNotification() {
        when(gameRepository.findByPhase(GamePhase.ACTIVE_PLAY)).thenReturn(List.of(expiredGame));

        turnTimeoutTask.checkTimeouts();

        verify(messagingTemplate).convertAndSendToUser(
                eq("user1"),
                eq("/queue/game-state"),
                any()
        );
    }

    @Test
    void checkTimeouts_nonMainActionPhase_delegatesToTurnService() {
        activeGame.setTurnExpiresAt(Instant.now().minusSeconds(30));
        when(gameRepository.findByPhase(GamePhase.ACTIVE_PLAY)).thenReturn(List.of(activeGame));
        GameStateDTO mockState = GameStateDTO.builder()
                .gameId("game2")
                .phase(GamePhase.ACTIVE_PLAY)
                .players(Map.of())
                .build();
        when(gameService.getGameState("game2")).thenReturn(mockState);

        turnTimeoutTask.checkTimeouts();

        verify(turnService).handleTimeout(activeGame);
    }

    @Test
    void checkTimeouts_notExpired_doesNotAdvance() {
        GameStateEntity notExpired = new GameStateEntity();
        notExpired.setGameId("game3");
        notExpired.setPhase(GamePhase.ACTIVE_PLAY);
        notExpired.setTurnPhase(TurnPhase.MAIN_ACTION);
        notExpired.setTurnPlayerId("user3");
        notExpired.setTurnExpiresAt(Instant.now().plusSeconds(60));

        when(gameRepository.findByPhase(GamePhase.ACTIVE_PLAY)).thenReturn(List.of(notExpired));

        turnTimeoutTask.checkTimeouts();

        verify(gameRepository, never()).save(any());
        verifyNoInteractions(messagingTemplate);
    }
}
