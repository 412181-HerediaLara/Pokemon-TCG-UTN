package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.MatchResultEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.VictoryType;
import ar.edu.utn.frc.tup.piii.dtos.common.ActiveCardDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.PlayerStateDTO;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.MatchResultRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.validation.DeckValidator;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * SPEC-GAME-001, SPEC-GAME-002
 * Service for game creation and lifecycle management.
 * Handles: createGame, joinGame, getGameState, concede, getHistory.
 * Orchestrates FSM transitions for the game lifecycle.
 */
@Service
public class GameService {

    private final GameJpaRepository gameRepository;
    private final DeckRepository deckRepository;
    private final MatchResultRepository matchResultRepository;
    private final GenericMapper genericMapper;
    private final GameSetupService gameSetupService;
    private final PlayerStateJpaRepository playerStateRepository;
    private final DeckValidator deckValidator;
    private final CardRepository cardRepository;

    public GameService(GameJpaRepository gameRepository, DeckRepository deckRepository,
                       MatchResultRepository matchResultRepository, GenericMapper genericMapper,
                       GameSetupService gameSetupService, PlayerStateJpaRepository playerStateRepository,
                       DeckValidator deckValidator, CardRepository cardRepository) {
        this.gameRepository = gameRepository;
        this.deckRepository = deckRepository;
        this.matchResultRepository = matchResultRepository;
        this.genericMapper = genericMapper;
        this.gameSetupService = gameSetupService;
        this.playerStateRepository = playerStateRepository;
        this.deckValidator = deckValidator;
        this.cardRepository = cardRepository;
    }

    /**
     * SPEC-GAME-001 — Create a new game in AWAITING_PLAYERS phase.
     *
     * @param userId the ID of the user creating the game
     * @param deckId the ID of the deck to use
     * @return the created game state as DTO
     */
    @Transactional
    public GameStateDTO createGame(String userId, String deckId) {
        if (cardRepository.count() == 0) {
            throw new IllegalStateException("Card catalog not synced yet. Deck validation and game creation are not available. Please wait for the sync to complete.");
        }

        if (deckId != null && !deckId.isBlank()) {
            validateDeckExists(deckId);
            validateDeckContent(deckId);
        }

        if (gameRepository.existsByPlayer1IdAndPhase(userId, GamePhase.AWAITING_PLAYERS)) {
            throw new InvalidMoveException("User already has an open game");
        }

        java.util.List<GamePhase> activePhases = java.util.List.of(GamePhase.ACTIVE_PLAY, GamePhase.SETUP);
        if (gameRepository.existsByPlayer1IdAndPhaseIn(userId, activePhases)
                || gameRepository.existsByPlayer2IdAndPhaseIn(userId, activePhases)) {
            throw new InvalidMoveException("User is already in an active game");
        }

        GameStateEntity entity = new GameStateEntity();
        entity.setGameId(UUID.randomUUID().toString());
        entity.setMatchCode(UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        entity.setPhase(GamePhase.AWAITING_PLAYERS);
        entity.setPlayer1Id(userId);
        entity.setPlayer1DeckId(deckId);

        gameRepository.save(entity);

        GameStateDTO dto = genericMapper.map(entity, GameStateDTO.class);
        enrichWithPlayerState(dto, entity);
        return dto;
    }

    /**
     * SPEC-GAME-002 — Join an existing game as the second player.
     * Transitions phase from AWAITING_PLAYERS to SETUP.
     *
     * @param gameId the ID of the game to join
     * @param userId the ID of the joining user
     * @param deckId the ID of the deck to use
     * @return the updated game state as DTO
     */
    @Transactional
    public GameStateDTO joinGame(String gameId, String userId, String deckId) {
        if (cardRepository.count() == 0) {
            throw new IllegalStateException("Card catalog not synced yet. Deck validation and game joining are not available. Please wait for the sync to complete.");
        }

        GameStateEntity entity = gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException("Game not found: " + gameId));

        if (entity.getPhase() != GamePhase.AWAITING_PLAYERS) {
            throw new InvalidMoveException("Game is not accepting players. Current phase: " + entity.getPhase());
        }

        if (entity.getPlayer2Id() != null) {
            throw new InvalidMoveException("Game already has two players");
        }

        if (userId.equals(entity.getPlayer1Id())) {
            throw new InvalidMoveException("Cannot join your own game");
        }

        java.util.List<GamePhase> activePhases = java.util.List.of(GamePhase.ACTIVE_PLAY, GamePhase.SETUP);
        if (gameRepository.existsByPlayer1IdAndPhaseIn(userId, activePhases)
                || gameRepository.existsByPlayer2IdAndPhaseIn(userId, activePhases)) {
            throw new InvalidMoveException("User is already in an active game");
        }

        if (deckId != null && !deckId.isBlank()) {
            validateDeckExists(deckId);
            validateDeckContent(deckId);
        }

        entity.setPlayer2Id(userId);
        entity.setPlayer2DeckId(deckId);
        gameRepository.save(entity);

        if (entity.getPlayer1DeckId() != null && entity.getPlayer2DeckId() != null) {
            startSetup(entity);
        }

        GameStateDTO dto = genericMapper.map(entity, GameStateDTO.class);
        enrichWithPlayerState(dto, entity);
        return dto;
    }

    /**
     * Retrieve the current game state by ID.
     *
     * @param gameId the ID of the game
     * @return the game state as DTO
     */
    @Transactional(readOnly = true)
    public GameStateDTO getGameState(String gameId) {
        GameStateEntity entity = gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException("Game not found: " + gameId));

        GameStateDTO dto = genericMapper.map(entity, GameStateDTO.class);
        enrichWithPlayerState(dto, entity);
        return dto;
    }

    public GameStateEntity getGameEntityById(String gameId) {
        return gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException("Game not found: " + gameId));
    }

    /**
     * SPEC-GAME-002 — Concede the game. The conceding player loses.
     *
     * @param gameId the ID of the game
     * @param userId the ID of the player conceding
     * @return the match result as DTO
     */
    @Transactional
    public MatchResultDTO concede(String gameId, String userId) {
        GameStateEntity entity = gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException("Game not found: " + gameId));

        if (entity.getPhase() == GamePhase.FINISHED) {
            throw new InvalidMoveException("Game is already finished");
        }

        String winnerUserId = determineWinner(entity, userId);

        entity.setPhase(GamePhase.FINISHED);
        gameRepository.save(entity);

        MatchResultEntity matchResult = new MatchResultEntity();
        matchResult.setGameId(gameId);
        matchResult.setWinnerId(winnerUserId);
        matchResult.setLoserId(userId);
        matchResult.setVictoryType(VictoryType.CONCEDE);
        matchResult.setPlayedAt(Instant.now());
        matchResultRepository.save(matchResult);

        return genericMapper.map(matchResult, MatchResultDTO.class);
    }

    /**
     * Retrieve match history for a game.
     *
     * @param gameId the ID of the game
     * @return the match result as DTO, or null if no result exists
     */
    @Transactional(readOnly = true)
    public MatchResultDTO getHistory(String gameId) {
        MatchResultEntity matchResultEntity = matchResultRepository.findByGameId(gameId);
        return genericMapper.map(matchResultEntity, MatchResultDTO.class);
    }

    public MatchResultDTO getLatestMatchResult(String gameId) {
        MatchResultEntity entity = matchResultRepository.findByGameId(gameId);
        return entity != null ? genericMapper.map(entity, MatchResultDTO.class) : null;
    }

    @Transactional
    public GameStateDTO setDeck(String gameId, String userId, String deckId) {
        GameStateEntity entity = gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException("Game not found: " + gameId));

        if (entity.getPhase() != GamePhase.AWAITING_PLAYERS) {
            throw new InvalidMoveException("Cannot set deck: game is not waiting for players");
        }

        validateDeckExists(deckId);
        validateDeckContent(deckId);

        if (userId.equals(entity.getPlayer1Id())) {
            entity.setPlayer1DeckId(deckId);
        } else if (userId.equals(entity.getPlayer2Id())) {
            entity.setPlayer2DeckId(deckId);
        } else {
            throw new InvalidMoveException("User is not a player in this game");
        }

        gameRepository.save(entity);

        if (entity.getPlayer1DeckId() != null && entity.getPlayer2DeckId() != null) {
            startSetup(entity);
            entity = gameRepository.findById(gameId)
                    .orElseThrow(() -> new GameNotFoundException("Game not found: " + gameId));
        }

        GameStateDTO dto = genericMapper.map(entity, GameStateDTO.class);
        enrichWithPlayerState(dto, entity);
        return dto;
    }

    private void startSetup(GameStateEntity entity) {
        entity.setPhase(GamePhase.SETUP);
        gameRepository.save(entity);
        gameSetupService.executeSETUP(entity);
    }

    @Transactional
    public GameStateDTO cancelGame(String gameId, String userId) {
        GameStateEntity entity = gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException("Game not found: " + gameId));

        if (entity.getPhase() != GamePhase.AWAITING_PLAYERS) {
            throw new InvalidMoveException("Game cannot be cancelled. Current phase: " + entity.getPhase());
        }

        if (!userId.equals(entity.getPlayer1Id())) {
            throw new InvalidMoveException("Only the host can cancel the game");
        }

        entity.setPhase(GamePhase.CANCELLED);
        entity.setPlayer1DeckId(null);
        gameRepository.save(entity);

        return genericMapper.map(entity, GameStateDTO.class);
    }

    @Transactional
    public GameStateDTO leaveGame(String gameId, String userId) {
        GameStateEntity entity = gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException("Game not found: " + gameId));

        if (!userId.equals(entity.getPlayer2Id())) {
            throw new InvalidMoveException("Only the second player can leave the lobby");
        }

        entity.setPlayer2Id(null);
        entity.setPlayer2DeckId(null);
        entity.setPhase(GamePhase.AWAITING_PLAYERS);
        entity.setTurnPhase(null);
        entity.setTurnPlayerId(null);
        entity.setTurnExpiresAt(null);
        gameRepository.save(entity);

        return genericMapper.map(entity, GameStateDTO.class);
    }

    private void validateDeckExists(String deckId) {
        if (!deckRepository.existsById(deckId)) {
            throw new InvalidMoveException("Deck not found: " + deckId);
        }
    }

    private void validateDeckContent(String deckId) {
        DeckEntity deckEntity = deckRepository.findById(deckId)
                .orElseThrow(() -> new InvalidMoveException("Deck not found: " + deckId));
        ar.edu.utn.frc.tup.piii.domains.model.Deck deck =
                genericMapper.map(deckEntity, ar.edu.utn.frc.tup.piii.domains.model.Deck.class);
        deckValidator.validate(deck);
    }

    public void handleSuddenDeath(GameStateEntity game) {
        gameSetupService.executeSuddenDeath(game);
    }

    private String determineWinner(GameStateEntity entity, String loserUserId) {
        if (entity.getPlayer1Id() != null && entity.getPlayer1Id().equals(loserUserId)) {
            return entity.getPlayer2Id();
        }
        if (entity.getPlayer2Id() != null && entity.getPlayer2Id().equals(loserUserId)) {
            return entity.getPlayer1Id();
        }
        return entity.getPlayer1Id();
    }

    private void enrichWithPlayerState(GameStateDTO dto, GameStateEntity gameEntity) {
        java.util.Map<String, PlayerStateDTO> players = new java.util.HashMap<>();
        if (gameEntity.getPlayer1Id() != null) {
            playerStateRepository.findById(gameEntity.getPlayer1Id())
                    .ifPresent(ps -> players.put(gameEntity.getPlayer1Id(), toPlayerStateDTO(ps)));
        }
        if (gameEntity.getPlayer2Id() != null) {
            playerStateRepository.findById(gameEntity.getPlayer2Id())
                    .ifPresent(ps -> players.put(gameEntity.getPlayer2Id(), toPlayerStateDTO(ps)));
        }
        dto.setPlayers(players);
    }

    public GameStateDTO enrichAndReturn(GameStateEntity entity) {
        GameStateDTO dto = genericMapper.map(entity, GameStateDTO.class);
        enrichWithPlayerState(dto, entity);
        return dto;
    }

    private PlayerStateDTO toPlayerStateDTO(PlayerStateEntity entity) {
        return PlayerStateDTO.builder()
                .playerId(entity.getPlayerId())
                .userId(entity.getUserId())
                .activePokemon(entity.getActivePokemon() != null ? toActiveCardDTO(entity.getActivePokemon()) : null)
                .hand(entity.getHand() != null
                        ? entity.getHand().stream().map(this::toActiveCardDTO).toList()
                        : java.util.List.of())
                .bench(entity.getBench() != null
                        ? entity.getBench().stream().map(this::toActiveCardDTO).toList()
                        : java.util.List.of())
                .deckCardIds(entity.getDeckCardIds() != null ? entity.getDeckCardIds() : java.util.List.of())
                .prizeCardIds(entity.getPrizeCardIds() != null ? entity.getPrizeCardIds() : java.util.List.of())
                .discardPile(entity.getDiscardPile() != null ? entity.getDiscardPile() : java.util.List.of())
                .mulligansReceived(entity.getMulligansReceived())
                .build();
    }

    private ActiveCardDTO toActiveCardDTO(ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity entity) {
        return ActiveCardDTO.builder()
                .instanceId(entity.getInstanceId())
                .staticCardId(entity.getStaticCardId())
                .damageCounters(entity.getDamageCounters())
                .attachedEnergyCount(entity.getAttachedEnergyCount())
                .statusConditions(entity.getStatusConditions() != null ? entity.getStatusConditions() : java.util.List.of())
                .attachedToolId(entity.getAttachedToolId())
                .build();
    }
}
