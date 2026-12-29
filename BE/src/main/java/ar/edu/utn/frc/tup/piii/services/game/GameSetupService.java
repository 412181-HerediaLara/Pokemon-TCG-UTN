package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.domains.enums.CardZone;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.domains.model.ActiveCard;
import ar.edu.utn.frc.tup.piii.domains.model.GameState;
import ar.edu.utn.frc.tup.piii.domains.model.PlayerState;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * SPEC-GAME-003
 * Service for game SETUP phase
 * Methods: executeSETUP(), shuffleDeck(), drawCards(), hasBasicPokemon(),
 *          applyMulligan(), placePrizeCards(), selectFirstPlayer()
 * Executes sequential automation without human intervention
 *
 * ================================================================
 * TODO PLAN A — Cuando GameStateEntity tenga columna JSONB
 * para almacenar Map<String, PlayerState>, hacer:
 *
 * 1. Inyectar ObjectMapper en el constructor.
 * 2. En executeSETUP(), DESPUES de construir el GameState:
 *       String playersJson = objectMapper.writeValueAsString(game.getPlayers());
 *       gameEntity.setPlayersStateJson(playersJson);
 *       gameRepository.save(gameEntity);
 * 3. En GameService.joinGame(), llamar a este service:
 *       GameState gameState = gameSetupService.executeSETUP(entity);
 *       // mapear gameState a DTO y devolver
 * ================================================================
 */
@Service
public class GameSetupService {

    private final CardRepository cardRepository;
    private final DeckRepository deckRepository;
    private final GameJpaRepository gameRepository;
    private final PlayerStateJpaRepository playerStateRepository;

    public GameSetupService(CardRepository cardRepository,
                            DeckRepository deckRepository,
                            GameJpaRepository gameRepository,
                            PlayerStateJpaRepository playerStateRepository) {
        this.cardRepository = cardRepository;
        this.deckRepository = deckRepository;
        this.gameRepository = gameRepository;
        this.playerStateRepository = playerStateRepository;
    }

    private static final int INITIAL_HAND_SIZE = 7;
    private static final int PRIZE_CARD_COUNT = 6;
    private static final int DECK_SIZE = 60;
    private static final int MAX_MULLIGAN_ATTEMPTS = 100;
    private static final long TURN_TIMEOUT_MINUTES = 2;

    /**
     * Orchestrates the full SETUP phase for both players.
     * Called after the second player joins (phase transitions to SETUP).
     *
     * @param gameEntity the game entity in SETUP phase
     * @return fully populated GameState ready for ACTIVE_PLAY
     */
    @Transactional
    public GameState executeSETUP(GameStateEntity gameEntity) {
        String player1Id = gameEntity.getPlayer1Id();
        String player2Id = gameEntity.getPlayer2Id();
        String gameId = gameEntity.getGameId();

        DeckEntity deck1 = deckRepository.findById(gameEntity.getPlayer1DeckId())
                .orElseThrow(() -> new IllegalStateException("Player1 deck not found: " + gameEntity.getPlayer1DeckId()));
        DeckEntity deck2 = deckRepository.findById(gameEntity.getPlayer2DeckId())
                .orElseThrow(() -> new IllegalStateException("Player2 deck not found: " + gameEntity.getPlayer2DeckId()));

        List<String> deck1CardIds = new ArrayList<>(deck1.getStaticCardIds());
        List<String> deck2CardIds = new ArrayList<>(deck2.getStaticCardIds());

        if (deck1CardIds.size() != DECK_SIZE || deck2CardIds.size() != DECK_SIZE) {
            throw new IllegalStateException("Both decks must have exactly " + DECK_SIZE + " cards");
        }

        // Build PlayerState objects
        PlayerState player1 = buildPlayerState(player1Id, player1Id, deck1CardIds);
        PlayerState player2 = buildPlayerState(player2Id, player2Id, deck2CardIds);

        // Build GameState
        Map<String, PlayerState> players = new LinkedHashMap<>();
        players.put(player1Id, player1);
        players.put(player2Id, player2);

        GameState game = GameState.builder()
                .gameId(gameId)
                .phase(GamePhase.SETUP)
                .players(players)
                .build();

        // Step 1: Shuffle both decks
        shuffleDeck(player1.getDeckCardIds());
        shuffleDeck(player2.getDeckCardIds());

        // Step 2: Draw initial 7 cards for each player
        drawCards(player1, INITIAL_HAND_SIZE);
        drawCards(player2, INITIAL_HAND_SIZE);

        // Step 3: Apply Mulligan rule
        applyMulligan(game, player1, player2);

        // Step 4: Place 6 prize cards for each player
        placePrizeCards(player1);
        placePrizeCards(player2);

        // Step 5: Select first player randomly
        selectFirstPlayer(game, player1Id, player2Id);

        // Persist game entity
        gameEntity.setPhase(GamePhase.ACTIVE_PLAY);
        gameEntity.setTurnPhase(TurnPhase.DRAW_CARD);
        gameEntity.setTurnPlayerId(game.getTurnPlayerId());
        gameEntity.setTurnExpiresAt(game.getTurnExpiresAt());
        gameRepository.save(gameEntity);

        // Persist player state entities
        String startingPlayerId = gameEntity.getTurnPlayerId();
        persistPlayerState(player1, player1.getPlayerId().equals(startingPlayerId));
        persistPlayerState(player2, player2.getPlayerId().equals(startingPlayerId));

        return game;
    }

    /**
     * Shuffles the deck card IDs in-place using Fisher-Yates algorithm.
     *
     * @param deckCardIds the list of card IDs to shuffle
     */
    public void shuffleDeck(List<String> deckCardIds) {
        Collections.shuffle(deckCardIds, new Random());
    }

    /**
     * Draws {@code count} cards from the top of the player's deck and adds them to the hand.
     * Creates an ActiveCard with a unique instanceId for each drawn card.
     *
     * @param player the player state to draw cards into
     * @param count  the number of cards to draw
     * @throws IllegalStateException if the deck does not have enough cards
     */
    public void drawCards(PlayerState player, int count) {
        List<String> deck = player.getDeckCardIds();
        if (deck.size() < count) {
            throw new IllegalStateException(
                    "Not enough cards in deck to draw " + count + ". Remaining: " + deck.size());
        }

        List<ActiveCard> hand = player.getHand();
        if (hand == null) {
            hand = new ArrayList<>();
            player.setHand(hand);
        }

        for (int i = 0; i < count; i++) {
            String cardId = deck.remove(0);

            ActiveCard activeCard = new ActiveCard();
            activeCard.setInstanceId(UUID.randomUUID().toString());
            activeCard.setStaticCardId(cardId);
            activeCard.setDamageCounters(0);
            activeCard.setAttachedEnergyCount(0);
            activeCard.setStatusConditions(new ArrayList<>());
            activeCard.setZone(CardZone.HAND);

            hand.add(activeCard);
        }
    }

    /**
     * Checks whether the player's hand contains at least one Basic Pokemon card.
     *
     * @param player the player state whose hand to inspect
     * @return true if at least one Basic Pokemon is in hand
     */
    public boolean hasBasicPokemon(PlayerState player) {
        List<ActiveCard> hand = player.getHand();
        if (hand == null || hand.isEmpty()) {
            return false;
        }

        for (ActiveCard activeCard : hand) {
            var entity = cardRepository.findById(activeCard.getStaticCardId()).orElse(null);
            if (entity instanceof PokemonCardEntity p
                    && "BASIC".equalsIgnoreCase(p.getStage())) {
                return true;
            }
        }

        return false;
    }

    /**
     * Applies the Mulligan rule:
     * - If a player has no Basic Pokemon in hand, they reshuffle and redraw 7 cards.
     * - The opponent draws 1 extra card per mulligan taken by the other player.
     * Both players are evaluated after initial draw.
     *
     * @param game     the current game state
     * @param player1  the first player's state
     * @param player2  the second player's state
     */
    public void applyMulligan(GameState game, PlayerState player1, PlayerState player2) {
        int player1ExtraDraws = 0;
        int player2ExtraDraws = 0;

        while (!hasBasicPokemon(player1)) {
            if (player2ExtraDraws >= MAX_MULLIGAN_ATTEMPTS) {
                throw new IllegalStateException(
                        "Mulligan limit exceeded for player 1. Deck may contain no Basic Pokemon "
                        + "or referenced cards do not exist in the database.");
            }
            returnHandToDeck(player1);
            shuffleDeck(player1.getDeckCardIds());
            drawCards(player1, INITIAL_HAND_SIZE);
            player2ExtraDraws++;
        }

        while (!hasBasicPokemon(player2)) {
            if (player1ExtraDraws >= MAX_MULLIGAN_ATTEMPTS) {
                throw new IllegalStateException(
                        "Mulligan limit exceeded for player 2. Deck may contain no Basic Pokemon "
                        + "or referenced cards do not exist in the database.");
            }
            returnHandToDeck(player2);
            shuffleDeck(player2.getDeckCardIds());
            drawCards(player2, INITIAL_HAND_SIZE);
            player1ExtraDraws++;
        }

        if (player2ExtraDraws > 0) {
            drawCards(player2, player2ExtraDraws);
        }
        if (player1ExtraDraws > 0) {
            drawCards(player1, player1ExtraDraws);
        }
    }

    /**
     * Places 6 prize cards from the top of the player's deck.
     * The prize cards are removed from the deck and stored in prizeCardIds.
     *
     * @param player the player state to place prize cards for
     * @throws IllegalStateException if the deck does not have enough cards
     */
    public void placePrizeCards(PlayerState player) {
        List<String> deck = player.getDeckCardIds();
        if (deck.size() < PRIZE_CARD_COUNT) {
            throw new IllegalStateException(
                    "Not enough cards in deck for prizes. Remaining: " + deck.size());
        }

        List<String> prizes = new ArrayList<>();
        for (int i = 0; i < PRIZE_CARD_COUNT; i++) {
            prizes.add(deck.remove(0));
        }

        player.setPrizeCardIds(prizes);
    }

    /**
     * Randomly selects the first player and initializes the turn phase.
     * Sets the game phase to ACTIVE_PLAY and turnPhase to DRAW_CARD.
     *
     * @param game      the game state to modify
     * @param player1Id the ID of player 1
     * @param player2Id the ID of player 2
     */
    public void selectFirstPlayer(GameState game, String player1Id, String player2Id) {
        String firstPlayerId = new Random().nextBoolean() ? player1Id : player2Id;

        game.setTurnPlayerId(firstPlayerId);
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.DRAW_CARD);
        game.setTurnExpiresAt(Instant.now().plus(Duration.ofMinutes(TURN_TIMEOUT_MINUTES)));
    }

    // ================================================================
    // Private helpers
    // ================================================================

    /**
     * Creates a new PlayerState with the given identities and deck.
     */
    private PlayerState buildPlayerState(String playerId, String userId, List<String> deckCardIds) {
        PlayerState playerState = new PlayerState();
        playerState.setPlayerId(playerId);
        playerState.setUserId(userId);
        playerState.setDeckCardIds(deckCardIds);
        playerState.setHand(new ArrayList<>());
        playerState.setBench(new ArrayList<>());
        playerState.setActivePokemon(null);
        playerState.setPrizeCardIds(new ArrayList<>());
        playerState.setDiscardPile(new ArrayList<>());
        return playerState;
    }

    /**
     * Returns all cards from the player's hand back to the deck.
     */
    private void returnHandToDeck(PlayerState player) {
        List<ActiveCard> hand = player.getHand();
        List<String> deck = player.getDeckCardIds();

        for (ActiveCard card : hand) {
            deck.add(card.getStaticCardId());
        }

        hand.clear();
    }

    /**
     * Converts an in-memory PlayerState to a PlayerStateEntity and persists it.
     */
    private void persistPlayerState(PlayerState player, boolean isStartingPlayer) {
        PlayerStateEntity entity = playerStateRepository.findById(player.getPlayerId())
                .orElse(new PlayerStateEntity());
        entity.setPlayerId(player.getPlayerId());
        entity.setUserId(player.getUserId());
        entity.setDeckCardIds(new ArrayList<>(player.getDeckCardIds()));
        entity.setPrizeCardIds(new ArrayList<>(player.getPrizeCardIds()));
        entity.setDiscardPile(new ArrayList<>());
        entity.setEnergyAttachedThisTurn(false);
        entity.setSupporterPlayedThisTurn(false);
        entity.setRetreatUsedThisTurn(false);
        entity.setStadiumPlayedThisTurn(false);
        entity.setFirstTurnPlayed(false);
        entity.setMustSkipDraw(isStartingPlayer);
        entity.setMulligansReceived(Math.max(0, player.getHand().size() - INITIAL_HAND_SIZE));

        // Convert hand ActiveCards to ActiveCardEntities
        List<ActiveCardEntity> handEntities = new ArrayList<>();
        if (player.getHand() != null) {
            for (ActiveCard card : player.getHand()) {
                handEntities.add(toActiveCardEntity(card, CardZone.HAND));
            }
        }
        entity.setHand(handEntities);

        // Convert bench ActiveCards to ActiveCardEntities
        List<ActiveCardEntity> benchEntities = new ArrayList<>();
        if (player.getBench() != null) {
            for (ActiveCard card : player.getBench()) {
                benchEntities.add(toActiveCardEntity(card, CardZone.BENCH));
            }
        }
        entity.setBench(benchEntities);

        // Convert activePokemon — always clear first so old game's card doesn't persist
        entity.setActivePokemon(null);
        if (player.getActivePokemon() != null) {
            entity.setActivePokemon(toActiveCardEntity(player.getActivePokemon(), CardZone.ACTIVE));
        }

        playerStateRepository.save(entity);
    }

    private ActiveCardEntity toActiveCardEntity(ActiveCard card, CardZone zone) {
        ActiveCardEntity entity = new ActiveCardEntity();
        entity.setInstanceId(card.getInstanceId());
        entity.setStaticCardId(card.getStaticCardId());
        entity.setDamageCounters(card.getDamageCounters());
        entity.setAttachedEnergyCount(card.getAttachedEnergyCount());
        entity.setZone(zone);
        entity.setStatusConditions(card.getStatusConditions() != null
                ? new ArrayList<>(card.getStatusConditions())
                : new ArrayList<>());
        entity.setEvolutionChainCardIds(new ArrayList<>());
        return entity;
    }

    @Transactional
    public void executeSuddenDeath(GameStateEntity game) {
        PlayerStateEntity player1 = playerStateRepository.findById(game.getPlayer1Id())
                .orElseThrow();
        PlayerStateEntity player2 = playerStateRepository.findById(game.getPlayer2Id())
                .orElseThrow();

        player1.setPrizeCardIds(new ArrayList<>());
        if (player1.getDeckCardIds() != null && !player1.getDeckCardIds().isEmpty()) {
            player1.getPrizeCardIds().add(player1.getDeckCardIds().remove(0));
        }

        player2.setPrizeCardIds(new ArrayList<>());
        if (player2.getDeckCardIds() != null && !player2.getDeckCardIds().isEmpty()) {
            player2.getPrizeCardIds().add(player2.getDeckCardIds().remove(0));
        }

        playerStateRepository.save(player1);
        playerStateRepository.save(player2);

        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId(new Random().nextBoolean()
                ? game.getPlayer1Id() : game.getPlayer2Id());
        game.setTurnExpiresAt(Instant.now().plus(Duration.ofMinutes(TURN_TIMEOUT_MINUTES)));

        gameRepository.save(game);
    }
}
