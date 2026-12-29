package ar.edu.utn.frc.tup.piii.websockets.broadcast;

import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.PlayerStateDTO;
import ar.edu.utn.frc.tup.piii.websockets.filter.FogOfWarFilter;
import ar.edu.utn.frc.tup.piii.websockets.message.GameEventMessage;
import ar.edu.utn.frc.tup.piii.websockets.session.GameSessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameBroadcastManagerTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Mock
    private FogOfWarFilter fogOfWarFilter;

    @Mock
    private GameSessionManager sessionManager;

    @InjectMocks
    private GameBroadcastManager broadcastManager;

    private GameStateDTO state;
    private PlayerStateDTO player1;
    private PlayerStateDTO player2;

    @BeforeEach
    void setUp() {
        player1 = PlayerStateDTO.builder()
                .playerId("p1").userId("user1").build();
        player2 = PlayerStateDTO.builder()
                .playerId("p2").userId("user2").build();

        state = GameStateDTO.builder()
                .gameId("game1")
                .phase(GamePhase.ACTIVE_PLAY)
                .turnPhase(TurnPhase.MAIN_ACTION)
                .players(Map.of("p1", player1, "p2", player2))
                .build();
    }

    @Test
    void registerSession_delegatesToSessionManager() {
        broadcastManager.registerSession("sess1", "game1", "user1");

        verify(sessionManager).register("sess1", "game1", "user1");
    }

    @Test
    void broadcastWithFog_nullState_doesNotSend() {
        broadcastManager.broadcastWithFog("game1", null, "EVENT");

        verifyNoInteractions(messagingTemplate, fogOfWarFilter);
    }

    @Test
    void broadcastWithFog_nullPlayers_doesNotSend() {
        GameStateDTO s = GameStateDTO.builder().gameId("g1").build();
        broadcastManager.broadcastWithFog("g1", s, "EVENT");

        verifyNoInteractions(messagingTemplate, fogOfWarFilter);
    }

    @Test
    void broadcastWithFog_twoPlayers_sendsFilteredStateToEach() {
        GameStateDTO filteredForP1 = GameStateDTO.builder().gameId("game1").build();
        GameStateDTO filteredForP2 = GameStateDTO.builder().gameId("game1").build();

        when(fogOfWarFilter.filterForPlayer(state, "p1")).thenReturn(filteredForP1);
        when(fogOfWarFilter.filterForPlayer(state, "p2")).thenReturn(filteredForP2);

        broadcastManager.broadcastWithFog("game1", state, "EVENT");

        verify(messagingTemplate, times(2)).convertAndSendToUser(
                anyString(), anyString(), any(GameEventMessage.class));
    }

    @Test
    void broadcastWithFog_filterCalledOncePerPlayer() {
        when(fogOfWarFilter.filterForPlayer(any(), any())).thenReturn(GameStateDTO.builder().build());

        broadcastManager.broadcastWithFog("game1", state, "EVENT");

        verify(fogOfWarFilter).filterForPlayer(state, "p1");
        verify(fogOfWarFilter).filterForPlayer(state, "p2");
    }

    @Test
    void broadcastGameOver_sendsToGameTopic() {
        MatchResultDTO result = MatchResultDTO.builder().winnerId("user1").build();

        broadcastManager.broadcastGameOver("game1", result, "CONCEDE");

        verify(messagingTemplate).convertAndSend(eq("/topic/game/game1"), any(GameEventMessage.class));
    }
}
