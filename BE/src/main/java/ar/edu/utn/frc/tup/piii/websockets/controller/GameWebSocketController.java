package ar.edu.utn.frc.tup.piii.websockets.controller;

import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;
import ar.edu.utn.frc.tup.piii.services.game.IGameEngineFacade;
import ar.edu.utn.frc.tup.piii.services.game.GameService;
import ar.edu.utn.frc.tup.piii.websockets.broadcast.GameBroadcastManager;
import ar.edu.utn.frc.tup.piii.websockets.message.ChatMessage;
import ar.edu.utn.frc.tup.piii.websockets.message.GameEventMessage;
import ar.edu.utn.frc.tup.piii.websockets.payload.GameWebSocketPayload;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.util.Map;

import java.time.Instant;

@Slf4j
@Controller
public class GameWebSocketController {

    private final IGameEngineFacade gameEngineFacade;
    private final GameService gameService;
    private final GameBroadcastManager broadcastManager;

    public GameWebSocketController(IGameEngineFacade gameEngineFacade,
                                    GameService gameService,
                                    GameBroadcastManager broadcastManager) {
        this.gameEngineFacade = gameEngineFacade;
        this.gameService = gameService;
        this.broadcastManager = broadcastManager;
    }

    @MessageMapping("/game.join")
    public void joinGame(GameWebSocketPayload payload, SimpMessageHeaderAccessor headerAccessor) {
        String sessionId = headerAccessor.getSessionId();
        broadcastManager.registerSession(sessionId, payload.getGameId(), payload.getUserId());
        log.info("Player {} joined game {} via WebSocket", payload.getUserId(), payload.getGameId());

        GameStateDTO state = gameService.getGameState(payload.getGameId());
        broadcastManager.broadcastWithFog(payload.getGameId(), state,
                GameEventMessage.TYPE_GAME_STATE);
    }

    @MessageMapping("/game.start")
    public void startGame(GameWebSocketPayload payload) {
        GameStateDTO state = gameEngineFacade.startGame(payload.getGameId());
        broadcastManager.broadcastWithFog(payload.getGameId(), state, GameEventMessage.TYPE_TURN_START);
    }

    @MessageMapping("/game.draw")
    public void drawCard(GameWebSocketPayload payload) {
        GameStateDTO state = gameEngineFacade.drawCard(payload.getGameId(), payload.getUserId());
        broadcastManager.broadcastWithFog(payload.getGameId(), state, GameEventMessage.TYPE_TURN_START);
    }

    @MessageMapping("/game.play")
    public void playCard(GameWebSocketPayload payload) {
        GameStateDTO state = gameEngineFacade.playCard(payload.getGameId(), payload.getUserId(),
                payload.getCardId(), payload.getActionType(), payload.getTargetInstanceId());
        broadcastManager.broadcastWithFog(payload.getGameId(), state, GameEventMessage.TYPE_GAME_STATE);
    }

    @MessageMapping("/game.attack")
    public void attack(GameWebSocketPayload payload) {
        int attackIndex = payload.getAttackIndex() != null ? payload.getAttackIndex() : 0;
        GameStateDTO state = gameEngineFacade.declareAttack(payload.getGameId(), payload.getUserId(), attackIndex);
        broadcastManager.broadcastWithFog(payload.getGameId(), state,
                GameEventMessage.TYPE_COMBAT_LOG + ":Attack executed");
        if (state.getPhase() == GamePhase.FINISHED || state.getPhase() == GamePhase.SUDDEN_DEATH) {
            MatchResultDTO result = gameService.getLatestMatchResult(payload.getGameId());
            broadcastManager.broadcastGameOver(payload.getGameId(), result, "Attack victory");
        }
    }

    @MessageMapping("/game.promote")
    public void promoteBench(GameWebSocketPayload payload) {
        GameStateDTO state = gameEngineFacade.promoteBench(
                payload.getGameId(), payload.getUserId(), payload.getBenchInstanceId());
        broadcastManager.broadcastWithFog(payload.getGameId(), state, GameEventMessage.TYPE_GAME_STATE);
        if (state.getPhase() == GamePhase.FINISHED || state.getPhase() == GamePhase.SUDDEN_DEATH) {
            MatchResultDTO result = gameService.getLatestMatchResult(payload.getGameId());
            broadcastManager.broadcastGameOver(payload.getGameId(), result, "Bench-out victory");
        }
    }

    @MessageMapping("/game.retreat")
    public void retreat(GameWebSocketPayload payload) {
        GameStateDTO state = gameEngineFacade.retreat(payload.getGameId(), payload.getUserId(),
                payload.getBenchTargetInstanceId());
        broadcastManager.broadcastWithFog(payload.getGameId(), state,
                GameEventMessage.TYPE_COMBAT_LOG + ":Pokemon retreated");
    }

    @MessageMapping("/game.endTurn")
    public void endTurn(GameWebSocketPayload payload) {
        GameStateDTO state = gameEngineFacade.endTurn(payload.getGameId(), payload.getUserId());
        broadcastManager.broadcastWithFog(payload.getGameId(), state, GameEventMessage.TYPE_TURN_START);
        if (state.getPhase() == GamePhase.FINISHED || state.getPhase() == GamePhase.SUDDEN_DEATH) {
            MatchResultDTO result = gameService.getLatestMatchResult(payload.getGameId());
            broadcastManager.broadcastGameOver(payload.getGameId(), result, "Turn-based victory");
        }
    }

    @MessageMapping("/game.concede")
    public void concede(GameWebSocketPayload payload) {
        MatchResultDTO result = gameEngineFacade.concede(payload.getGameId(), payload.getUserId());
        broadcastManager.broadcastGameOver(payload.getGameId(), result, "CONCEDE");
    }

    @MessageMapping("/game.chat")
    public void chat(ChatMessage chatMessage) {
        chatMessage.setTimestamp(Instant.now());
        log.info("Chat in game {} from {}: {}", chatMessage.getGameId(), chatMessage.getSenderId(),
                chatMessage.getMessage());
        broadcastManager.broadcastChat(chatMessage.getGameId(), chatMessage);
    }

    @MessageExceptionHandler
    @SendToUser("/queue/errors")
    public Map<String, String> handleException(Exception ex) {
        log.warn("WS game error: {}", ex.getMessage());
        return Map.of("type", "GAME_ERROR", "message", ex.getMessage() != null ? ex.getMessage() : "Unknown error");
    }
}
