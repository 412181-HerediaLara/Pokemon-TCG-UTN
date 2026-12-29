package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.MatchResultRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.validation.MoveValidator;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TurnServiceTest {

    @Mock
    private GameJpaRepository gameRepository;
    @Mock
    private PlayerStateJpaRepository playerRepository;
    @Mock
    private MatchResultRepository matchResultRepository;
    @Mock
    private MoveValidator moveValidator;
    @Mock
    private GenericMapper genericMapper;
    @Mock
    private GameService gameService;

    private TurnService turnService;

    private GameStateEntity game;
    private PlayerStateEntity currentPlayer;
    private PlayerStateEntity opponentPlayer;

    @Captor
    private ArgumentCaptor<GameStateEntity> gameCaptor;
    @Captor
    private ArgumentCaptor<PlayerStateEntity> playerCaptor;

    @BeforeEach
    void setUp() {
        turnService = new TurnService(gameRepository, playerRepository,
                matchResultRepository, moveValidator, genericMapper, gameService);

        when(gameService.enrichAndReturn(any())).thenAnswer(inv -> {
            GameStateEntity entity = inv.getArgument(0);
            GameStateDTO dto = GameStateDTO.builder()
                    .gameId(entity.getGameId())
                    .phase(entity.getPhase())
                    .turnPhase(entity.getTurnPhase())
                    .turnPlayerId(entity.getTurnPlayerId())
                    .players(java.util.Map.of())
                    .build();
            return dto;
        });

        game = new GameStateEntity();
        game.setGameId("game-1");
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.DRAW_CARD);
        game.setTurnPlayerId("player1");
        game.setPlayer1Id("player1");
        game.setPlayer2Id("player2");

        currentPlayer = new PlayerStateEntity();
        currentPlayer.setPlayerId("player1");
        currentPlayer.setUserId("player1");
        currentPlayer.setHand(new ArrayList<>());
        currentPlayer.setBench(new ArrayList<>());
        currentPlayer.setDeckCardIds(new ArrayList<>(List.of("card1", "card2", "card3")));
        currentPlayer.setPrizeCardIds(new ArrayList<>(List.of("prize1", "prize2")));
        currentPlayer.setEnergyAttachedThisTurn(false);
        currentPlayer.setSupporterPlayedThisTurn(false);
        currentPlayer.setRetreatUsedThisTurn(false);

        opponentPlayer = new PlayerStateEntity();
        opponentPlayer.setPlayerId("player2");
        opponentPlayer.setUserId("player2");
        opponentPlayer.setHand(new ArrayList<>());
        opponentPlayer.setBench(new ArrayList<>());
        opponentPlayer.setDeckCardIds(new ArrayList<>(List.of("c1", "c2", "c3")));
        opponentPlayer.setPrizeCardIds(new ArrayList<>(List.of("p1", "p2")));
        opponentPlayer.setEnergyAttachedThisTurn(false);
        opponentPlayer.setSupporterPlayedThisTurn(false);
        opponentPlayer.setRetreatUsedThisTurn(false);
        opponentPlayer.setActivePokemon(new ActiveCardEntity());

        GameStateDTO dto = new GameStateDTO();
        dto.setGameId("game-1");
        lenient().when(genericMapper.map(any(GameStateEntity.class), eq(GameStateDTO.class)))
                .thenReturn(dto);
    }

    @Test
    void isPlayerTurn_returnsTrue() {
        assertTrue(turnService.isPlayerTurn(game, "player1"));
    }

    @Test
    void isPlayerTurn_returnsFalse() {
        assertFalse(turnService.isPlayerTurn(game, "player2"));
    }

    @Test
    void getCurrentPhase_returnsDrawCard() {
        assertEquals(TurnPhase.DRAW_CARD, turnService.getCurrentPhase(game));
    }

    @Test
    void executeDrawCard_normalFlow() {
        currentPlayer.setFirstTurnPlayed(true);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(currentPlayer));

        turnService.executeDrawCard(game, "player1");

        assertEquals(2, currentPlayer.getDeckCardIds().size());
        assertEquals(1, currentPlayer.getHand().size());
        assertEquals("card1", currentPlayer.getHand().get(0).getStaticCardId());
        verify(playerRepository).save(playerCaptor.capture());
        verify(gameRepository).save(gameCaptor.capture());
        assertEquals(TurnPhase.MAIN_ACTION, gameCaptor.getValue().getTurnPhase());
    }

    @Test
    void executeDrawCard_wrongPhase_throwsException() {
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        assertThrows(InvalidMoveException.class,
                () -> turnService.executeDrawCard(game, "player1"));
    }

    @Test
    void executeDrawCard_emptyDeck_finishesGame() {
        currentPlayer.setFirstTurnPlayed(true);
        currentPlayer.setDeckCardIds(new ArrayList<>());
        when(playerRepository.findById("player1")).thenReturn(Optional.of(currentPlayer));

        turnService.executeDrawCard(game, "player1");

        assertEquals(GamePhase.FINISHED, game.getPhase());
        verify(gameRepository).save(gameCaptor.capture());
        assertEquals(GamePhase.FINISHED, gameCaptor.getValue().getPhase());
    }

    @Test
    void transitionToMainAction_setsPhase() {
        turnService.transitionToMainAction(game);

        verify(gameRepository).save(gameCaptor.capture());
        assertEquals(TurnPhase.MAIN_ACTION, gameCaptor.getValue().getTurnPhase());
    }

    @Test
    void startFirstTurn_setsDrawCardPhase() {
        turnService.startFirstTurn(game);

        verify(gameRepository).save(gameCaptor.capture());
        assertEquals(TurnPhase.DRAW_CARD, gameCaptor.getValue().getTurnPhase());
        assertNotNull(gameCaptor.getValue().getTurnExpiresAt());
    }

    @Test
    void transitionToAttack_success() {
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        turnService.transitionToAttack(game);

        verify(gameRepository).save(gameCaptor.capture());
        assertEquals(TurnPhase.ATTACK_EXECUTION, gameCaptor.getValue().getTurnPhase());
    }

    @Test
    void transitionToAttack_wrongPhase_throwsException() {
        game.setTurnPhase(TurnPhase.DRAW_CARD);
        assertThrows(InvalidMoveException.class,
                () -> turnService.transitionToAttack(game));
    }

    @Test
    void executeBetweenTurns_normalFlow() {
        currentPlayer.setActivePokemon(null);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(currentPlayer));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(opponentPlayer));

        turnService.executeBetweenTurns(game);

        verify(playerRepository).save(playerCaptor.capture());
        verify(gameRepository).save(gameCaptor.capture());
        assertEquals("player2", game.getTurnPlayerId());
        assertEquals(TurnPhase.DRAW_CARD, game.getTurnPhase());
    }

    @Test
    void executeBetweenTurns_resetsFlags() {
        currentPlayer.setActivePokemon(null);
        currentPlayer.setEnergyAttachedThisTurn(true);
        currentPlayer.setSupporterPlayedThisTurn(true);
        currentPlayer.setRetreatUsedThisTurn(true);

        when(playerRepository.findById("player1")).thenReturn(Optional.of(currentPlayer));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(opponentPlayer));

        turnService.executeBetweenTurns(game);

        assertFalse(currentPlayer.isEnergyAttachedThisTurn());
        assertFalse(currentPlayer.isSupporterPlayedThisTurn());
        assertFalse(currentPlayer.isRetreatUsedThisTurn());
    }

    @Test
    void executeBetweenTurns_statusEffectPoisoned() {
        ActiveCardEntity active = new ActiveCardEntity();
        active.setInstanceId("active-1");
        active.setStatusConditions(new ArrayList<>(List.of(CardState.POISONED)));
        active.setDamageCounters(0);
        currentPlayer.setActivePokemon(active);

        when(playerRepository.findById("player1")).thenReturn(Optional.of(currentPlayer));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(opponentPlayer));

        turnService.executeBetweenTurns(game);

        assertEquals(1, active.getDamageCounters());
    }

    @Test
    void executeBetweenTurns_deckOut_finishesGame() {
        currentPlayer.setActivePokemon(null);
        opponentPlayer.setDeckCardIds(new ArrayList<>());

        when(playerRepository.findById("player1")).thenReturn(Optional.of(currentPlayer));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(opponentPlayer));

        turnService.executeBetweenTurns(game);

        assertEquals(GamePhase.FINISHED, game.getPhase());
        verify(matchResultRepository).save(any());
    }

    @Test
    void executeBetweenTurns_benchOut_finishesGame() {
        // Opponent had pokemon placed before (all KO'd now) — bench-out should fire
        opponentPlayer.setActivePokemon(null);
        opponentPlayer.setBench(new ArrayList<>());
        opponentPlayer.setHasPlacedPokemon(true);
        currentPlayer.setActivePokemon(null);
        currentPlayer.setDeckCardIds(new ArrayList<>(List.of("c1")));
        currentPlayer.setFirstTurnPlayed(true);

        when(playerRepository.findById("player1")).thenReturn(Optional.of(currentPlayer));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(opponentPlayer));

        turnService.executeBetweenTurns(game);

        assertEquals(GamePhase.FINISHED, game.getPhase());
        verify(matchResultRepository).save(any());
    }

    @Test
    void executeBetweenTurns_benchOut_skippedWhenOpponentNeverPlaced() {
        // Opponent timed out on turn 1 without placing any pokemon — must NOT trigger bench-out
        opponentPlayer.setActivePokemon(null);
        opponentPlayer.setBench(new ArrayList<>());
        opponentPlayer.setHasPlacedPokemon(false);
        currentPlayer.setActivePokemon(null);
        currentPlayer.setDeckCardIds(new ArrayList<>(List.of("c1")));
        currentPlayer.setFirstTurnPlayed(true);

        when(playerRepository.findById("player1")).thenReturn(Optional.of(currentPlayer));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(opponentPlayer));

        turnService.executeBetweenTurns(game);

        assertNotEquals(GamePhase.FINISHED, game.getPhase());
        verify(matchResultRepository, never()).save(any());
    }

    // --- between-turns: special condition processing ---
    @Test
    void executeBetweenTurns_poisonDamageApplied() {
        // TODO: set currentPlayer.getActivePokemon().setStatusConditions(List.of(CardState.POISONED))
        // TODO: stub playerRepository for both players
        // TODO: call turnService.executeBetweenTurns(game)
        // TODO: assert activePokemon.getDamageCounters() increased by 1 (Poison = 1 counter = 10 damage)
    }

    @Test
    void executeBetweenTurns_burnCoinFlip_headsNoDamage() {
        // TODO: set currentPlayer.getActivePokemon().setStatusConditions(List.of(CardState.BURNED))
        // TODO: stub playerRepository for both players
        // TODO: call turnService.executeBetweenTurns(game)
        // TODO: verify that if the coin flip returns heads, no burn counters are added to the active pokemon
        // NOTE: Burn coin flip: tails = 2 damage counters added; heads = no additional damage
    }

    @Test
    void executeBetweenTurns_sleepCoinFlip_headsWakesUp() {
        // TODO: set currentPlayer.getActivePokemon().setStatusConditions(List.of(CardState.ASLEEP))
        // TODO: stub playerRepository for both players
        // TODO: call turnService.executeBetweenTurns(game)
        // TODO: verify that if coin flip returns heads, CardState.ASLEEP is removed from statusConditions
    }

    @Test
    void executeBetweenTurns_paralyzedClearedAfterTurn() {
        // TODO: set currentPlayer.getActivePokemon().setStatusConditions(List.of(CardState.PARALYZED))
        // TODO: stub playerRepository for both players
        // TODO: call turnService.executeBetweenTurns(game)
        // TODO: assert that CardState.PARALYZED is NOT present in statusConditions after between-turns processing
        // NOTE: Paralyzed is always cured between turns (no coin flip needed)
    }

    @Test
    void executeBetweenTurns_orderOfProcessing_poisonBeforeBurn() {
        // TODO: set currentPlayer.getActivePokemon() with both POISONED and BURNED
        // TODO: stub playerRepository for both players
        // TODO: call turnService.executeBetweenTurns(game)
        // TODO: verify damage counters reflect Poison damage (1 counter) applied before Burn (2 counters)
        // NOTE: Processing order per rules: (1) Poisoned → (2) Burned → (3) Asleep → (4) Paralyzed
    }

    @Test
    void handleTimeout_fromMainAction() {
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(currentPlayer));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(opponentPlayer));

        turnService.handleTimeout(game);

        assertEquals("player2", game.getTurnPlayerId());
    }

    @Test
    void handleTimeout_fromAttackExecution() {
        game.setTurnPhase(TurnPhase.ATTACK_EXECUTION);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(currentPlayer));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(opponentPlayer));

        turnService.handleTimeout(game);

        assertEquals("player2", game.getTurnPlayerId());
    }

    @Test
    void handleTimeout_fromBetweenTurns() {
        game.setTurnPhase(TurnPhase.BETWEEN_TURNS);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(currentPlayer));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(opponentPlayer));

        turnService.handleTimeout(game);

        assertEquals("player2", game.getTurnPlayerId());
    }
}
