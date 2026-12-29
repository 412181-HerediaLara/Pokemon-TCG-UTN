package ar.edu.utn.frc.tup.piii.websockets.controller;

import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.services.game.GameEngineFacade;
import ar.edu.utn.frc.tup.piii.services.game.GameService;
import ar.edu.utn.frc.tup.piii.websockets.broadcast.GameBroadcastManager;
import ar.edu.utn.frc.tup.piii.websockets.message.ChatMessage;
import ar.edu.utn.frc.tup.piii.websockets.payload.GameWebSocketPayload;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameWebSocketControllerTest {

    @Mock
    private GameEngineFacade gameEngineFacade;
    @Mock
    private GameService gameService;
    @Mock
    private GameBroadcastManager broadcastManager;

    @InjectMocks
    private GameWebSocketController controller;

    private GameWebSocketPayload payload;
    private GameStateDTO gameStateDTO;
    private GameStateDTO resultStateDTO;

    @BeforeEach
    void setUp() {
        payload = new GameWebSocketPayload();
        payload.setGameId("game1");
        payload.setUserId("user1");
        payload.setCardId("card1");
        payload.setTargetInstanceId("target1");
        payload.setActionType("PLAY_BASIC");
        payload.setAttackIndex(0);
        payload.setBenchTargetInstanceId("bench1");

        gameStateDTO = GameStateDTO.builder()
                .gameId("game1")
                .phase(GamePhase.ACTIVE_PLAY)
                .turnPhase(TurnPhase.MAIN_ACTION)
                .players(Map.of())
                .build();

        resultStateDTO = GameStateDTO.builder()
                .gameId("game1")
                .phase(GamePhase.ACTIVE_PLAY)
                .turnPhase(TurnPhase.ATTACK_EXECUTION)
                .players(Map.of())
                .build();
    }

    @Test
    void joinGame_registersSessionAndBroadcasts() {
        SimpMessageHeaderAccessor headerAccessor = mock(SimpMessageHeaderAccessor.class);
        when(headerAccessor.getSessionId()).thenReturn("sess1");
        when(gameService.getGameState("game1")).thenReturn(gameStateDTO);

        controller.joinGame(payload, headerAccessor);

        verify(broadcastManager).registerSession("sess1", "game1", "user1");
        verify(broadcastManager).broadcastWithFog(eq("game1"), eq(gameStateDTO), anyString());
    }

    @Test
    void startGame_delegatesToFacadeAndBroadcasts() {
        when(gameEngineFacade.startGame("game1")).thenReturn(resultStateDTO);

        controller.startGame(payload);

        verify(gameEngineFacade).startGame("game1");
        verify(broadcastManager).broadcastWithFog("game1", resultStateDTO, "TURN_START");
    }

    @Test
    void drawCard_delegatesToFacadeAndBroadcasts() {
        when(gameEngineFacade.drawCard("game1", "user1")).thenReturn(resultStateDTO);

        controller.drawCard(payload);

        verify(gameEngineFacade).drawCard("game1", "user1");
        verify(broadcastManager).broadcastWithFog("game1", resultStateDTO, "TURN_START");
    }

    @Test
    void playCard_playBasic_delegatesToFacade() {
        when(gameEngineFacade.playCard("game1", "user1", "card1", "PLAY_BASIC", "target1"))
                .thenReturn(resultStateDTO);

        controller.playCard(payload);

        verify(gameEngineFacade).playCard("game1", "user1", "card1", "PLAY_BASIC", "target1");
        verify(broadcastManager).broadcastWithFog("game1", resultStateDTO, "GAME_STATE_UPDATE");
    }

    @Test
    void playCard_attachEnergy_delegatesToFacade() {
        payload.setActionType("ATTACH_ENERGY");
        when(gameEngineFacade.playCard("game1", "user1", "card1", "ATTACH_ENERGY", "target1"))
                .thenReturn(resultStateDTO);

        controller.playCard(payload);

        verify(gameEngineFacade).playCard("game1", "user1", "card1", "ATTACH_ENERGY", "target1");
    }

    @Test
    void playCard_evolve_delegatesToFacade() {
        payload.setActionType("EVOLVE");
        when(gameEngineFacade.playCard("game1", "user1", "card1", "EVOLVE", "target1"))
                .thenReturn(resultStateDTO);

        controller.playCard(payload);

        verify(gameEngineFacade).playCard("game1", "user1", "card1", "EVOLVE", "target1");
    }

    @Test
    void playCard_trainer_delegatesToFacade() {
        payload.setActionType("TRAINER");
        when(gameEngineFacade.playCard("game1", "user1", "card1", "TRAINER", "target1"))
                .thenReturn(resultStateDTO);

        controller.playCard(payload);

        verify(gameEngineFacade).playCard("game1", "user1", "card1", "TRAINER", "target1");
    }

    @Test
    void playCard_unknownType_throwsInvalidMoveException() {
        payload.setActionType("INVALID");
        String gameId = payload.getGameId();
        String userId = payload.getUserId();
        String cardId = payload.getCardId();
        String actionType = payload.getActionType();
        String target = payload.getTargetInstanceId();
        when(gameEngineFacade.playCard(gameId, userId, cardId, actionType, target))
                .thenThrow(new InvalidMoveException("Unknown action type: INVALID"));

        assertThrows(InvalidMoveException.class, () -> controller.playCard(payload));
    }

    @Test
    void attack_delegatesToFacadeAndBroadcasts() {
        when(gameEngineFacade.declareAttack("game1", "user1", 0)).thenReturn(resultStateDTO);

        controller.attack(payload);

        verify(gameEngineFacade).declareAttack("game1", "user1", 0);
        verify(broadcastManager).broadcastWithFog("game1", resultStateDTO, "COMBAT_LOG:Attack executed");
    }

    @Test
    void attack_nullIndex_defaultsToZero() {
        payload.setAttackIndex(null);
        when(gameEngineFacade.declareAttack("game1", "user1", 0)).thenReturn(resultStateDTO);

        controller.attack(payload);

        verify(gameEngineFacade).declareAttack("game1", "user1", 0);
    }

    @Test
    void retreat_delegatesToFacadeAndBroadcasts() {
        when(gameEngineFacade.retreat("game1", "user1", "bench1")).thenReturn(resultStateDTO);

        controller.retreat(payload);

        verify(gameEngineFacade).retreat("game1", "user1", "bench1");
        verify(broadcastManager).broadcastWithFog("game1", resultStateDTO, "COMBAT_LOG:Pokemon retreated");
    }

    @Test
    void endTurn_executesBetweenTurns() {
        GameStateDTO ongoingState = GameStateDTO.builder()
                .gameId("game1").phase(GamePhase.ACTIVE_PLAY)
                .players(Map.of())
                .build();
        when(gameEngineFacade.endTurn("game1", "user1")).thenReturn(ongoingState);

        controller.endTurn(payload);

        verify(gameEngineFacade).endTurn("game1", "user1");
        verify(broadcastManager).broadcastWithFog("game1", ongoingState, "TURN_START");
        verify(broadcastManager, never()).broadcastGameOver(any(), any(), any());
    }

    @Test
    void endTurn_finishedPhase_broadcastsGameOver() {
        GameStateDTO finishedState = GameStateDTO.builder()
                .gameId("game1").phase(GamePhase.FINISHED)
                .players(Map.of())
                .build();
        when(gameEngineFacade.endTurn("game1", "user1")).thenReturn(finishedState);

        controller.endTurn(payload);

        verify(gameEngineFacade).endTurn("game1", "user1");
        verify(broadcastManager).broadcastGameOver("game1", null, "Turn-based victory");
    }

    @Test
    void concede_delegatesToFacadeAndBroadcastsGameOver() {
        MatchResultDTO result = MatchResultDTO.builder().winnerId("user2").build();
        when(gameEngineFacade.concede("game1", "user1")).thenReturn(result);

        controller.concede(payload);

        verify(gameEngineFacade).concede("game1", "user1");
        verify(broadcastManager).broadcastGameOver("game1", result, "CONCEDE");
    }

    @Test
    void promoteBench_normalFlow() {
        payload.setBenchInstanceId("bench1");
        GameStateDTO ongoingState = GameStateDTO.builder()
                .gameId("game1").phase(GamePhase.ACTIVE_PLAY).players(Map.of()).build();
        when(gameEngineFacade.promoteBench("game1", "user1", "bench1")).thenReturn(ongoingState);

        controller.promoteBench(payload);

        verify(gameEngineFacade).promoteBench("game1", "user1", "bench1");
        verify(broadcastManager).broadcastWithFog("game1", ongoingState, "GAME_STATE_UPDATE");
        verify(broadcastManager, never()).broadcastGameOver(any(), any(), any());
    }

    @Test
    void promoteBench_finishedPhase_broadcastsGameOver() {
        payload.setBenchInstanceId("bench1");
        GameStateDTO finishedState = GameStateDTO.builder()
                .gameId("game1").phase(GamePhase.FINISHED).players(Map.of()).build();
        MatchResultDTO result = MatchResultDTO.builder().winnerId("user2").build();
        when(gameEngineFacade.promoteBench("game1", "user1", "bench1")).thenReturn(finishedState);
        when(gameService.getLatestMatchResult("game1")).thenReturn(result);

        controller.promoteBench(payload);

        verify(gameEngineFacade).promoteBench("game1", "user1", "bench1");
        verify(broadcastManager).broadcastWithFog("game1", finishedState, "GAME_STATE_UPDATE");
        verify(broadcastManager).broadcastGameOver("game1", result, "Bench-out victory");
    }

    @Test
    void chat_delegatesAndBroadcasts() {
        ChatMessage chatMessage = new ChatMessage("game1", "user1", "Player1", "Hello!", null);

        controller.chat(chatMessage);

        assertNotNull(chatMessage.getTimestamp());
        verify(broadcastManager).broadcastChat("game1", chatMessage);
    }

    @Test
    void handleException_withMessage() {
        Exception ex = new RuntimeException("Something broke");

        Map<String, String> result = controller.handleException(ex);

        assertEquals("GAME_ERROR", result.get("type"));
        assertEquals("Something broke", result.get("message"));
    }

    @Test
    void handleException_nullMessage() {
        Exception ex = new RuntimeException();

        Map<String, String> result = controller.handleException(ex);

        assertEquals("GAME_ERROR", result.get("type"));
        assertEquals("Unknown error", result.get("message"));
    }

    @Test
    void attack_finishedPhase_broadcastsGameOver() {
        GameStateDTO finishedState = GameStateDTO.builder()
                .gameId("game1").phase(GamePhase.FINISHED).players(Map.of()).build();
        MatchResultDTO result = MatchResultDTO.builder().winnerId("user2").build();
        when(gameEngineFacade.declareAttack("game1", "user1", 0)).thenReturn(finishedState);
        when(gameService.getLatestMatchResult("game1")).thenReturn(result);

        controller.attack(payload);

        verify(gameEngineFacade).declareAttack("game1", "user1", 0);
        verify(broadcastManager).broadcastGameOver("game1", result, "Attack victory");
    }

    @Test
    void endTurn_suddenDeathPhase_broadcastsGameOver() {
        GameStateDTO suddenDeathState = GameStateDTO.builder()
                .gameId("game1").phase(GamePhase.SUDDEN_DEATH).players(Map.of()).build();
        MatchResultDTO result = MatchResultDTO.builder().winnerId("user1").build();
        when(gameEngineFacade.endTurn("game1", "user1")).thenReturn(suddenDeathState);
        when(gameService.getLatestMatchResult("game1")).thenReturn(result);

        controller.endTurn(payload);

        verify(gameEngineFacade).endTurn("game1", "user1");
        verify(broadcastManager).broadcastGameOver("game1", result, "Turn-based victory");
    }
}
