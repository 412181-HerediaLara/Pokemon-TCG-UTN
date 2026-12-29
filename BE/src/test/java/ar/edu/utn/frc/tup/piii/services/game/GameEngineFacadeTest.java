package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.services.validation.MoveValidator;
import ar.edu.utn.frc.tup.piii.websockets.broadcast.GameBroadcastManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameEngineFacadeTest {

    @Mock
    private GameService gameService;
    @Mock
    private TurnService turnService;
    @Mock
    private AttackPipeline attackPipeline;
    @Mock
    private MainActionService mainActionService;
    @Mock
    private PokemonSwitchService pokemonSwitchService;
    @Mock
    private MoveValidator moveValidator;
    @Mock
    private GameLogService gameLogService;
    @Mock
    private PlayerStateJpaRepository playerStateRepository;
    @Mock
    private CardService cardService;
    @Mock
    private GameBroadcastManager broadcastManager;

    @InjectMocks
    private GameEngineFacade gameEngineFacade;

    private GameStateEntity game;
    private GameStateDTO expectedDTO;
    private PlayerStateEntity player;

    @BeforeEach
    void setUp() {
        game = new GameStateEntity();
        game.setGameId("game-1");
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId("player1");
        game.setPlayer1Id("player1");
        game.setPlayer2Id("player2");

        expectedDTO = GameStateDTO.builder()
                .gameId("game-1")
                .phase(GamePhase.ACTIVE_PLAY)
                .turnPhase(TurnPhase.MAIN_ACTION)
                .build();

        player = new PlayerStateEntity();
        player.setPlayerId("player1");
        player.setUserId("user1");
        player.setHand(List.of());
        player.setBench(List.of());

        lenient().when(gameService.getGameEntityById("game-1")).thenReturn(game);
        lenient().when(playerStateRepository.findById("player1")).thenReturn(Optional.of(player));
    }

    @Test
    void startGame_delegatesToTurnService() {
        when(turnService.startFirstTurn(game)).thenReturn(expectedDTO);

        GameStateDTO result = gameEngineFacade.startGame("game-1");

        assertSame(expectedDTO, result);
        verify(turnService).startFirstTurn(game);
    }

    @Test
    void drawCard_delegatesToTurnService() {
        when(turnService.executeDrawCard(game, "player1")).thenReturn(expectedDTO);

        GameStateDTO result = gameEngineFacade.drawCard("game-1", "player1");

        assertSame(expectedDTO, result);
        verify(turnService).executeDrawCard(game, "player1");
        verify(gameLogService).logAction(game, "player1", "DRAW_CARD", "Drew a card");
        verify(broadcastManager).broadcastLog("game-1", "Drew a card");
    }

    @Test
    void playCard_PLAY_BASIC() {
        when(mainActionService.playBasicPokemon(game, "player1", "card-1", null)).thenReturn(expectedDTO);

        GameStateDTO result = gameEngineFacade.playCard("game-1", "player1", "card-1", "PLAY_BASIC", null);

        assertSame(expectedDTO, result);
        verify(mainActionService).playBasicPokemon(game, "player1", "card-1", null);
        verify(gameLogService).logAction(any(), eq("player1"), eq("PLAY_BASIC"), anyString());
        verify(broadcastManager).broadcastLog(eq("game-1"), anyString());
    }

    @Test
    void playCard_ATTACH_ENERGY() {
        when(mainActionService.attachEnergy(game, "player1", "card-1", "target-1")).thenReturn(expectedDTO);

        GameStateDTO result = gameEngineFacade.playCard("game-1", "player1", "card-1", "ATTACH_ENERGY", "target-1");

        assertSame(expectedDTO, result);
        verify(mainActionService).attachEnergy(game, "player1", "card-1", "target-1");
    }

    @Test
    void playCard_EVOLVE() {
        when(mainActionService.evolvePokemon(game, "player1", "card-1", "target-1")).thenReturn(expectedDTO);

        GameStateDTO result = gameEngineFacade.playCard("game-1", "player1", "card-1", "EVOLVE", "target-1");

        assertSame(expectedDTO, result);
        verify(mainActionService).evolvePokemon(game, "player1", "card-1", "target-1");
    }

    @Test
    void playCard_TRAINER() {
        when(mainActionService.playTrainerCard(game, "player1", "card-1")).thenReturn(expectedDTO);

        GameStateDTO result = gameEngineFacade.playCard("game-1", "player1", "card-1", "TRAINER", null);

        assertSame(expectedDTO, result);
        verify(mainActionService).playTrainerCard(game, "player1", "card-1");
    }

    @Test
    void playCard_ATTACH_TOOL() {
        when(mainActionService.playTool(game, "player1", "card-1", "target-1")).thenReturn(expectedDTO);

        GameStateDTO result = gameEngineFacade.playCard("game-1", "player1", "card-1", "ATTACH_TOOL", "target-1");

        assertSame(expectedDTO, result);
        verify(mainActionService).playTool(game, "player1", "card-1", "target-1");
    }

    @Test
    void playCard_unknownAction_throws() {
        assertThrows(InvalidMoveException.class,
                () -> gameEngineFacade.playCard("game-1", "player1", "card-1", "UNKNOWN", null));
    }

    @Test
    void playCard_wrongTurnPhase_throws() {
        game.setTurnPhase(TurnPhase.DRAW_CARD);

        assertThrows(InvalidMoveException.class,
                () -> gameEngineFacade.playCard("game-1", "player1", "card-1", "PLAY_BASIC", null));
    }

    @Test
    void declareAttack_delegatesToPipeline() {
        when(attackPipeline.executeFull(game, "player1", 0)).thenReturn(expectedDTO);

        GameStateDTO result = gameEngineFacade.declareAttack("game-1", "player1", 0);

        assertSame(expectedDTO, result);
        verify(attackPipeline).executeFull(game, "player1", 0);
        verify(gameLogService).logAction(game, "player1", "ATTACK", "Used attack");
        verify(broadcastManager).broadcastLog("game-1", "Used attack");
    }

    @Test
    void promoteBench_delegates() {
        when(pokemonSwitchService.promoteBench(game, "player1", "bench-1")).thenReturn(expectedDTO);

        GameStateDTO result = gameEngineFacade.promoteBench("game-1", "player1", "bench-1");

        assertSame(expectedDTO, result);
        verify(pokemonSwitchService).promoteBench(game, "player1", "bench-1");
        verify(gameLogService).logAction(any(), eq("player1"), eq("PROMOTE"), anyString());
        verify(broadcastManager).broadcastLog(eq("game-1"), anyString());
    }

    @Test
    void retreat_delegates() {
        ActiveCardEntity active = new ActiveCardEntity();
        active.setInstanceId("active-1");
        active.setStaticCardId("pikachu-1");
        player.setActivePokemon(active);
        CardDTO cardDTO = CardDTO.builder().name("Pikachu").build();
        lenient().when(playerStateRepository.findByUserId("player1")).thenReturn(Optional.of(player));
        when(cardService.getCardById("pikachu-1")).thenReturn(Optional.of(cardDTO));
        when(pokemonSwitchService.retreat(game, "player1", "bench-1")).thenReturn(expectedDTO);

        GameStateDTO result = gameEngineFacade.retreat("game-1", "player1", "bench-1");

        assertSame(expectedDTO, result);
        verify(pokemonSwitchService).retreat(game, "player1", "bench-1");
        verify(gameLogService).logAction(game, "player1", "RETREAT", "Retreated Pikachu");
        verify(broadcastManager).broadcastLog("game-1", "Retreated Pikachu");
    }

    @Test
    void endTurn_normalFlow() {
        ActiveCardEntity active = new ActiveCardEntity();
        active.setInstanceId("active-1");
        player.setActivePokemon(active);
        when(playerStateRepository.findById("player1")).thenReturn(Optional.of(player));
        when(turnService.executeBetweenTurns(game)).thenReturn(expectedDTO);

        GameStateDTO result = gameEngineFacade.endTurn("game-1", "player1");

        assertSame(expectedDTO, result);
        verify(turnService).executeBetweenTurns(game);
        verify(gameLogService).logAction(game, "player1", "END_TURN", "Ended turn");
        verify(broadcastManager).broadcastLog("game-1", "Ended turn");
    }

    @Test
    void endTurn_noActivePokemon_throws() {
        player.setActivePokemon(null);
        when(playerStateRepository.findById("player1")).thenReturn(Optional.of(player));

        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> gameEngineFacade.endTurn("game-1", "player1"));
        assertTrue(ex.getMessage().contains("Activo"));
    }

    @Test
    void endTurn_wrongTurnPhase_throws() {
        game.setTurnPhase(TurnPhase.DRAW_CARD);

        assertThrows(InvalidMoveException.class,
                () -> gameEngineFacade.endTurn("game-1", "player1"));
    }

    @Test
    void concede_delegates() {
        MatchResultDTO matchResult = MatchResultDTO.builder().winnerId("player2").build();
        when(gameService.concede("game-1", "player1")).thenReturn(matchResult);

        MatchResultDTO result = gameEngineFacade.concede("game-1", "player1");

        assertSame(matchResult, result);
        verify(gameService).concede("game-1", "player1");
        verify(gameLogService).logAction(game, "player1", "CONCEDE", "Conceded the game");
        verify(broadcastManager).broadcastLog("game-1", "Conceded the game");
    }

    @Test
    void playCard_facadeValidatesTurnOwnership() {
        doThrow(new InvalidMoveException("Not your turn"))
                .when(moveValidator).validateTurnOwnership(game, "player2");

        assertThrows(InvalidMoveException.class,
                () -> gameEngineFacade.playCard("game-1", "player2", "card-1", "PLAY_BASIC", null));
    }

    @Test
    void endTurn_facadeValidatesTurnOwnership() {
        doThrow(new InvalidMoveException("Not your turn"))
                .when(moveValidator).validateTurnOwnership(game, "player2");

        assertThrows(InvalidMoveException.class,
                () -> gameEngineFacade.endTurn("game-1", "player2"));
    }
}
