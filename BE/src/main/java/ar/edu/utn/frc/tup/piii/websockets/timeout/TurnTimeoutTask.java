package ar.edu.utn.frc.tup.piii.websockets.timeout;

import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.services.game.GameService;
import ar.edu.utn.frc.tup.piii.services.game.TurnService;
import ar.edu.utn.frc.tup.piii.websockets.broadcast.GameBroadcastManager;
import ar.edu.utn.frc.tup.piii.websockets.message.GameEventMessage;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class TurnTimeoutTask {

    private final GameJpaRepository gameRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final GameBroadcastManager broadcastManager;
    private final GameService gameService;
    private final TurnService turnService;
    private final ScheduledExecutorService scheduler;

    public TurnTimeoutTask(GameJpaRepository gameRepository,
                           SimpMessagingTemplate messagingTemplate,
                           GameBroadcastManager broadcastManager,
                           GameService gameService,
                           TurnService turnService) {
        this.gameRepository = gameRepository;
        this.messagingTemplate = messagingTemplate;
        this.broadcastManager = broadcastManager;
        this.gameService = gameService;
        this.turnService = turnService;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "turn-timeout");
            t.setDaemon(true);
            return t;
        });
    }

    @PostConstruct
    public void start() {
        scheduler.scheduleAtFixedRate(this::checkTimeouts, 10, 10, TimeUnit.SECONDS);
        log.info("Turn timeout checker started (interval: 10s)");
    }

    @PreDestroy
    public void stop() {
        scheduler.shutdown();
        log.info("Turn timeout checker stopped");
    }

    void checkTimeouts() {
        try {
            List<GameStateEntity> activeGames = gameRepository.findByPhase(GamePhase.ACTIVE_PLAY);
            Instant now = Instant.now();

            for (GameStateEntity game : activeGames) {
                if (game.getTurnExpiresAt() != null && now.isAfter(game.getTurnExpiresAt())) {
                    handleTimeout(game);
                }
            }
        } catch (Exception e) {
            log.error("Error in turn timeout check: {}", e.getMessage());
        }
    }

    private void handleTimeout(GameStateEntity game) {
        log.info("Turn timeout for game {} (turn: {})", game.getGameId(), game.getTurnPhase());

        TurnPhase phase = game.getTurnPhase();
        if (phase == null) return;

        try {
            turnService.handleTimeout(game);
            notifyPlayer(game, "Your turn has timed out.");
            broadcastGameState(game);
        } catch (Exception e) {
            log.error("Failed to handle timeout for game {}: {}", game.getGameId(), e.getMessage());
        }
    }

    private void broadcastGameState(GameStateEntity game) {
        try {
            GameStateDTO state = gameService.getGameState(game.getGameId());
            broadcastManager.broadcastWithFog(game.getGameId(), state, GameEventMessage.TYPE_INFO + ":Turn timed out");
        } catch (Exception e) {
            log.error("Failed to broadcast state after timeout for game {}: {}", game.getGameId(), e.getMessage());
        }
    }

    private void notifyPlayer(GameStateEntity game, String message) {
        GameEventMessage event = GameEventMessage.of(GameEventMessage.TYPE_INFO, message);
        if (game.getTurnPlayerId() != null) {
            messagingTemplate.convertAndSendToUser(game.getTurnPlayerId(), "/queue/game-state", event);
        }
    }
}
