package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.MatchResultEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.domains.enums.CardZone;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.domains.enums.VictoryType;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.MatchResultRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.validation.MoveValidator;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * SPEC-GAME-004, SPEC-GAME-007
 * Service for turn phase management (FSM).
 * Controls the 4 sub-phases: DRAW_CARD -> MAIN_ACTION -> ATTACK_EXECUTION -> BETWEEN_TURNS.
 * Manages automatic transitions and timeouts.
 */
@Service
public class TurnService {

    private static final Duration TURN_TIMEOUT_SECONDS = Duration.ofSeconds(30);

    private final GameJpaRepository gameRepository;
    private final PlayerStateJpaRepository playerRepository;
    private final MatchResultRepository matchResultRepository;
    private final MoveValidator moveValidator;
    private final GenericMapper genericMapper;
    private final GameService gameService;

    public TurnService(GameJpaRepository gameRepository,
                       PlayerStateJpaRepository playerRepository,
                       MatchResultRepository matchResultRepository,
                       MoveValidator moveValidator,
                       GenericMapper genericMapper,
                       GameService gameService) {
        this.gameRepository = gameRepository;
        this.playerRepository = playerRepository;
        this.matchResultRepository = matchResultRepository;
        this.moveValidator = moveValidator;
        this.genericMapper = genericMapper;
        this.gameService = gameService;
    }

    /**
     * Check if it's the given player's turn.
     *
     * @param game the game state
     * @param userId the user ID to check
     * @return true if it's the user's turn
     */
    public boolean isPlayerTurn(GameStateEntity game, String userId) {
        return game.getTurnPlayerId().equals(userId);
    }

    /**
     * Get the current turn phase.
     *
     * @param game the game state
     * @return the current TurnPhase
     */
    public TurnPhase getCurrentPhase(GameStateEntity game) {
        return game.getTurnPhase();
    }

    /**
     * SPEC-GAME-004 — Execute the mandatory draw at the start of a turn.
     * Validates phase, checks for DECK_OUT, draws one card, transitions to MAIN_ACTION.
     *
     * @param game the game state
     * @param userId the ID of the player drawing
     * @return the updated game state
     * @throws InvalidMoveException if not in DRAW_CARD phase or deck is empty
     */
    @Transactional
    public GameStateDTO executeDrawCard(GameStateEntity game, String userId) {
        if (!game.getTurnPlayerId().equals(userId)) {
            throw new InvalidMoveException("It is not your turn to draw.");
        }
        if (game.getTurnPhase() != TurnPhase.DRAW_CARD) {
            throw new InvalidMoveException("Cannot draw: current phase is " + game.getTurnPhase());
        }

        PlayerStateEntity player = playerRepository.findById(game.getTurnPlayerId())
                .orElseThrow(() -> new InvalidMoveException("Player state not found"));

        if (player.isMustSkipDraw()) {
            player.setMustSkipDraw(false);
            playerRepository.save(player);
            game.setTurnPhase(TurnPhase.MAIN_ACTION);
            game.setTurnExpiresAt(Instant.now().plus(TURN_TIMEOUT_SECONDS));
            gameRepository.save(game);
            return gameService.enrichAndReturn(game);
        }

        if (player.getDeckCardIds() == null || player.getDeckCardIds().isEmpty()) {
            game.setPhase(GamePhase.FINISHED);
            gameRepository.save(game);
            return gameService.enrichAndReturn(game);
        }

        String cardId = player.getDeckCardIds().remove(0);

        ActiveCardEntity drawnCard = new ActiveCardEntity();
        drawnCard.setInstanceId(UUID.randomUUID().toString());
        drawnCard.setStaticCardId(cardId);
        drawnCard.setDamageCounters(0);
        drawnCard.setAttachedEnergyCount(0);
        drawnCard.setStatusConditions(new ArrayList<>());
        drawnCard.setZone(CardZone.HAND);

        if (player.getHand() == null) {
            player.setHand(new ArrayList<>());
        }
        player.getHand().add(drawnCard);

        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnExpiresAt(Instant.now().plus(TURN_TIMEOUT_SECONDS));

        playerRepository.save(player);
        gameRepository.save(game);

        return gameService.enrichAndReturn(game);
    }

    /**
     * Transition from DRAW_CARD to MAIN_ACTION automatically.
     * Used after initial setup or forced transitions.
     *
     * @param game the game state
     * @return the updated game state
     */
    @Transactional
    public GameStateDTO transitionToMainAction(GameStateEntity game) {
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnExpiresAt(Instant.now().plus(TURN_TIMEOUT_SECONDS));

        gameRepository.save(game);

        return gameService.enrichAndReturn(game);
    }

    /**
     * Start the first turn of the game after setup.
     * Sets phase to DRAW_CARD with a fresh turn timer.
     *
     * @param game the game state
     * @return the updated game state
     */
    @Transactional
    public GameStateDTO startFirstTurn(GameStateEntity game) {
        game.setTurnPhase(TurnPhase.DRAW_CARD);
        game.setTurnExpiresAt(Instant.now().plus(TURN_TIMEOUT_SECONDS));

        gameRepository.save(game);

        return gameService.enrichAndReturn(game);
    }

    /**
     * Transition from MAIN_ACTION to ATTACK_EXECUTION when player declares an attack.
     *
     * @param game the game state
     * @return the updated game state
     */
    @Transactional
    public GameStateDTO transitionToAttack(GameStateEntity game) {
        if (game.getTurnPhase() != TurnPhase.MAIN_ACTION) {
            throw new InvalidMoveException("Cannot attack: current phase is " + game.getTurnPhase());
        }

        game.setTurnPhase(TurnPhase.ATTACK_EXECUTION);

        gameRepository.save(game);

        return gameService.enrichAndReturn(game);
    }

    /**
     * SPEC-GAME-007 — Process end-of-turn logic.
     * 1. Process status effects (poison, burn, etc.)
     * 2. Check victory conditions
     * 3. Swap turn to opponent
     * 4. Reset to DRAW_CARD phase with fresh timer
     *
     * @param game the game state
     * @return the updated game state
     */
    @Transactional
    public GameStateDTO executeBetweenTurns(GameStateEntity game) {
        PlayerStateEntity activePlayer = playerRepository.findById(game.getTurnPlayerId())
                .orElseThrow(() -> new InvalidMoveException("Player state not found"));

        String opponentId = getOpponentId(game, game.getTurnPlayerId());
        PlayerStateEntity opponent = playerRepository.findById(opponentId)
                .orElseThrow(() -> new InvalidMoveException("Opponent state not found"));

        // Process status effects on active and bench Pokemon (inline to avoid model mismatch)
        if (activePlayer.getActivePokemon() != null) {
            processStatusEffects(activePlayer.getActivePokemon());
        }
        if (activePlayer.getBench() != null) {
            for (ActiveCardEntity benchCard : activePlayer.getBench()) {
                processStatusEffects(benchCard);
            }
        }

        // Check victory: opponent deck out (opponent will draw next turn)
        if (checkDeckOut(opponent)) {
            game.setPhase(GamePhase.FINISHED);
            gameRepository.save(game);
            createMatchResult(game, game.getTurnPlayerId(), opponentId, VictoryType.DECK_OUT);
            return gameService.enrichAndReturn(game);
        }

        // Check victory: opponent has no Pokemon in play (active + bench).
        // Guard with activePlayer.isFirstTurnPlayed() so this doesn't fire on Turn 1
        // before the opponent has had a chance to place their initial pokemon.
        if (checkBenchOut(opponent) && activePlayer.isFirstTurnPlayed() && opponent.isHasPlacedPokemon()) {
            game.setPhase(GamePhase.FINISHED);
            gameRepository.save(game);
            createMatchResult(game, game.getTurnPlayerId(), opponentId, VictoryType.BENCH_OUT);
            return gameService.enrichAndReturn(game);
        }

        // Reset per-turn flags
        activePlayer.setEnergyAttachedThisTurn(false);
        activePlayer.setSupporterPlayedThisTurn(false);
        activePlayer.setRetreatUsedThisTurn(false);
        activePlayer.setStadiumPlayedThisTurn(false);
        if (!activePlayer.isFirstTurnPlayed()) {
            activePlayer.setFirstTurnPlayed(true);
        }
        playerRepository.save(activePlayer);

        // Swap turn to opponent
        game.setTurnPlayerId(opponentId);
        game.setTurnPhase(TurnPhase.DRAW_CARD);
        game.setTurnExpiresAt(Instant.now().plus(TURN_TIMEOUT_SECONDS));

        gameRepository.save(game);

        return gameService.enrichAndReturn(game);
    }

    /**
     * Inline status effect processing for ActiveCardEntity.
     * Order: POISONED → BURNED → ASLEEP → PARALYZED
     */
    private void processStatusEffects(ActiveCardEntity card) {
        Random random = new Random();
        List<CardState> conditions = card.getStatusConditions();
        if (conditions == null || conditions.isEmpty()) {
            return;
        }

        // POISONED - always +1 damage counter
        if (conditions.contains(CardState.POISONED)) {
            card.setDamageCounters(card.getDamageCounters() + 1);
        }

        // BURNED - +2 damage counters on tails
        if (conditions.contains(CardState.BURNED)) {
            if (!random.nextBoolean()) { // tails
                card.setDamageCounters(card.getDamageCounters() + 2);
            } else {
                conditions.remove(CardState.BURNED); // heads: cured
            }
        }

        // ASLEEP - heads wakes up
        if (conditions.contains(CardState.ASLEEP) && random.nextBoolean()) {
            conditions.remove(CardState.ASLEEP);
        }

        // PARALYZED - auto-cured (exactly 1 turn)
        if (conditions.contains(CardState.PARALYZED)) {
            conditions.remove(CardState.PARALYZED);
        }
    }

    private boolean checkDeckOut(PlayerStateEntity player) {
        return player.getDeckCardIds() == null || player.getDeckCardIds().isEmpty();
    }

    private boolean checkBenchOut(PlayerStateEntity player) {
        return player.getActivePokemon() == null
                && (player.getBench() == null || player.getBench().isEmpty());
    }

    /**
     * Handle turn timeout by auto-skipping the current phase.
     * MAIN_ACTION -> BETWEEN_TURNS (no attack declared)
     * ATTACK_EXECUTION -> BETWEEN_TURNS (fallback)
     * BETWEEN_TURNS -> execute normally
     * DRAW_CARD -> execute normally (should not happen)
     *
     * @param game the game state
     * @return the updated game state
     */
    @Transactional
    public GameStateDTO handleTimeout(GameStateEntity game) {
        switch (game.getTurnPhase()) {
            case MAIN_ACTION:
                return executeBetweenTurns(game);
            case ATTACK_EXECUTION:
                return executeBetweenTurns(game);
            case BETWEEN_TURNS:
                return executeBetweenTurns(game);
            case DRAW_CARD:
                return executeBetweenTurns(game);
            default:
                return gameService.enrichAndReturn(game);
        }
    }

    private String getOpponentId(GameStateEntity game, String playerId) {
        if (playerId.equals(game.getPlayer1Id())) {
            return game.getPlayer2Id();
        }
        return game.getPlayer1Id();
    }

    private void createMatchResult(GameStateEntity game, String winnerId, String loserId, VictoryType victoryType) {
        MatchResultEntity matchResult = new MatchResultEntity();
        matchResult.setGameId(game.getGameId());
        matchResult.setWinnerId(winnerId);
        matchResult.setLoserId(loserId);
        matchResult.setVictoryType(victoryType);
        matchResult.setPlayedAt(java.time.Instant.now());
        matchResultRepository.save(matchResult);
    }
}
