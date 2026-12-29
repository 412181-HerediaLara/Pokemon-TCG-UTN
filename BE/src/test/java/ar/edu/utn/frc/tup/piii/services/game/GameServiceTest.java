package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.MatchResultEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.VictoryType;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.domains.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.domains.model.Deck;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidDeckException;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.MatchResultRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.validation.DeckValidator;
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

import org.mockito.InjectMocks;

import java.time.Instant;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GameServiceTest {

    @Mock
    private GameJpaRepository gameRepository;
    @Mock
    private DeckRepository deckRepository;
    @Mock
    private MatchResultRepository matchResultRepository;
    @Mock
    private GenericMapper genericMapper;
    @Mock
    private GameSetupService gameSetupService;
    @Mock
    private PlayerStateJpaRepository playerStateRepository;
    @Mock
    private DeckValidator deckValidator;
    @Mock
    private CardRepository cardRepository;

    private GameService gameService;

    private GameStateEntity gameEntity;
    private GameStateDTO gameDto;

    @Captor
    private ArgumentCaptor<GameStateEntity> gameCaptor;
    @Captor
    private ArgumentCaptor<MatchResultEntity> matchCaptor;

    @BeforeEach
    void setUp() {
        gameService = new GameService(gameRepository, deckRepository,
                matchResultRepository, genericMapper, gameSetupService,
                playerStateRepository, deckValidator, cardRepository);

        when(cardRepository.count()).thenReturn(1L);

        gameEntity = new GameStateEntity();
        gameEntity.setGameId("game-1");
        gameEntity.setMatchCode("ABC123");
        gameEntity.setPhase(GamePhase.AWAITING_PLAYERS);
        gameEntity.setPlayer1Id("player1");
        gameEntity.setPlayer1DeckId("deck1");

        gameDto = new GameStateDTO();
        gameDto.setGameId("game-1");
        lenient().when(genericMapper.map(any(GameStateEntity.class), eq(GameStateDTO.class)))
                .thenReturn(gameDto);
        lenient().when(deckRepository.existsById(anyString())).thenReturn(true);
        lenient().when(gameRepository.findById("game1")).thenReturn(Optional.of(gameEntity));
        lenient().when(deckRepository.findById("deck1")).thenReturn(Optional.of(new DeckEntity()));
        lenient().when(deckRepository.findById("deck2")).thenReturn(Optional.of(new DeckEntity()));
        lenient().when(genericMapper.map(any(DeckEntity.class), eq(Deck.class))).thenReturn(new Deck());
    }

    // --- createGame ---
    @Test
    void createGame_normalFlow() {
        when(gameRepository.existsByPlayer1IdAndPhase("player1", GamePhase.AWAITING_PLAYERS))
                .thenReturn(false);
        when(gameRepository.existsByPlayer1IdAndPhaseIn(eq("player1"), anyList()))
                .thenReturn(false);
        when(genericMapper.map(any(GameStateEntity.class), eq(GameStateDTO.class)))
                .thenReturn(gameDto);

        GameStateDTO result = gameService.createGame("player1", "deck1");

        assertNotNull(result);
        verify(gameRepository).save(any(GameStateEntity.class));
    }

    @Test
    void createGame_alreadyOpenGame_throwsException() {
        when(gameRepository.existsByPlayer1IdAndPhase("player1", GamePhase.AWAITING_PLAYERS))
                .thenReturn(true);

        assertThrows(InvalidMoveException.class,
                () -> gameService.createGame("player1", "deck1"));
    }

    @Test
    void createGame_alreadyInActiveGame_throwsException() {
        when(gameRepository.existsByPlayer1IdAndPhase("player1", GamePhase.AWAITING_PLAYERS))
                .thenReturn(false);
        when(gameRepository.existsByPlayer1IdAndPhaseIn(eq("player1"), anyList()))
                .thenReturn(true);

        assertThrows(InvalidMoveException.class,
                () -> gameService.createGame("player1", "deck1"));
    }

    // --- joinGame ---
    @Test
    void joinGame_normalFlow() {
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));
        when(gameRepository.existsByPlayer1IdAndPhaseIn(eq("player2"), anyList()))
                .thenReturn(false);
        when(gameRepository.existsByPlayer2IdAndPhaseIn(eq("player2"), anyList()))
                .thenReturn(false);
        when(genericMapper.map(any(GameStateEntity.class), eq(GameStateDTO.class)))
                .thenReturn(gameDto);

        gameService.joinGame("game-1", "player2", "deck2");

        assertEquals("player2", gameEntity.getPlayer2Id());
        verify(gameRepository, atLeastOnce()).save(gameEntity);
    }

    @Test
    void joinGame_gameNotFound_throwsException() {
        when(gameRepository.findById("game-1")).thenReturn(Optional.empty());

        assertThrows(GameNotFoundException.class,
                () -> gameService.joinGame("game-1", "player2", "deck2"));
    }

    @Test
    void joinGame_notAwaitingPlayers_throwsException() {
        gameEntity.setPhase(GamePhase.ACTIVE_PLAY);
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));

        assertThrows(InvalidMoveException.class,
                () -> gameService.joinGame("game-1", "player2", "deck2"));
    }

    @Test
    void joinGame_alreadyHasTwoPlayers_throwsException() {
        gameEntity.setPlayer2Id("player2");
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));

        assertThrows(InvalidMoveException.class,
                () -> gameService.joinGame("game-1", "player3", "deck2"));
    }

    @Test
    void joinGame_ownGame_throwsException() {
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));

        assertThrows(InvalidMoveException.class,
                () -> gameService.joinGame("game-1", "player1", "deck2"));
    }

    @Test
    void joinGame_bothDecksReady_triggersSetup() {
        gameEntity.setPlayer1DeckId("deck1");
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));
        when(gameRepository.existsByPlayer1IdAndPhaseIn(eq("player2"), anyList()))
                .thenReturn(false);
        when(gameRepository.existsByPlayer2IdAndPhaseIn(eq("player2"), anyList()))
                .thenReturn(false);

        gameService.joinGame("game-1", "player2", "deck2");

        verify(gameSetupService).executeSETUP(gameEntity);
    }

    // --- getGameState ---
    @Test
    void getGameState_found() {
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));

        GameStateDTO result = gameService.getGameState("game-1");

        assertNotNull(result);
    }

    @Test
    void getGameState_notFound_throwsException() {
        when(gameRepository.findById("game-1")).thenReturn(Optional.empty());

        assertThrows(GameNotFoundException.class,
                () -> gameService.getGameState("game-1"));
    }

    // --- concede ---
    @Test
    void concede_normalFlow() {
        gameEntity.setPhase(GamePhase.ACTIVE_PLAY);
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));
        MatchResultDTO matchDto = new MatchResultDTO();
        when(genericMapper.map(any(MatchResultEntity.class), eq(MatchResultDTO.class)))
                .thenReturn(matchDto);

        MatchResultDTO result = gameService.concede("game-1", "player1");

        assertNotNull(result);
        assertEquals(GamePhase.FINISHED, gameEntity.getPhase());
        verify(matchResultRepository).save(any(MatchResultEntity.class));
    }

    @Test
    void concede_alreadyFinished_throwsException() {
        gameEntity.setPhase(GamePhase.FINISHED);
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));

        assertThrows(InvalidMoveException.class,
                () -> gameService.concede("game-1", "player1"));
    }

    // --- setDeck ---
    @Test
    void setDeck_normalFlow() {
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));
        when(deckRepository.existsById("deck1")).thenReturn(true);

        gameService.setDeck("game-1", "player1", "deck1");

        verify(gameRepository).save(gameEntity);
    }

    @Test
    void setDeck_gameNotAwaiting_throwsException() {
        gameEntity.setPhase(GamePhase.ACTIVE_PLAY);
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));

        assertThrows(InvalidMoveException.class,
                () -> gameService.setDeck("game-1", "player1", "deck1"));
    }

    @Test
    void setDeck_userNotPlayer_throwsException() {
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));

        assertThrows(InvalidMoveException.class,
                () -> gameService.setDeck("game-1", "player3", "deck1"));
    }

    // --- cancelGame ---
    @Test
    void cancelGame_normalFlow() {
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));

        gameService.cancelGame("game-1", "player1");

        assertEquals(GamePhase.CANCELLED, gameEntity.getPhase());
        verify(gameRepository).save(gameEntity);
    }

    @Test
    void cancelGame_notHost_throwsException() {
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));

        assertThrows(InvalidMoveException.class,
                () -> gameService.cancelGame("game-1", "player2"));
    }

    @Test
    void cancelGame_notAwaiting_throwsException() {
        gameEntity.setPhase(GamePhase.ACTIVE_PLAY);
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));

        assertThrows(InvalidMoveException.class,
                () -> gameService.cancelGame("game-1", "player1"));
    }

    // --- leaveGame ---
    @Test
    void leaveGame_normalFlow() {
        gameEntity.setPlayer2Id("player2");
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));

        gameService.leaveGame("game-1", "player2");

        assertNull(gameEntity.getPlayer2Id());
        assertNull(gameEntity.getPlayer2DeckId());
        assertEquals(GamePhase.AWAITING_PLAYERS, gameEntity.getPhase());
    }

    @Test
    void leaveGame_notPlayer2_throwsException() {
        when(gameRepository.findById("game-1")).thenReturn(Optional.of(gameEntity));

        assertThrows(InvalidMoveException.class,
                () -> gameService.leaveGame("game-1", "player1"));
    }

    // --- getHistory ---
    @Test
    void getHistory_found() {
        MatchResultEntity matchResult = new MatchResultEntity();
        matchResult.setGameId("game-1");
        when(matchResultRepository.findByGameId("game-1")).thenReturn(matchResult);
        MatchResultDTO dto = new MatchResultDTO();
        when(genericMapper.map(matchResult, MatchResultDTO.class)).thenReturn(dto);

        MatchResultDTO result = gameService.getHistory("game-1");

        assertNotNull(result);
    }

    @Test
    void joinGame_validatesDeckContent() {
        when(gameRepository.existsByPlayer1IdAndPhaseIn(any(), any())).thenReturn(false);
        when(gameRepository.existsByPlayer2IdAndPhaseIn(any(), any())).thenReturn(false);

        gameService.joinGame("game1", "user2", "deck2");

        verify(deckValidator).validate(any());
    }

    @Test
    void joinGame_rejectsInvalidDeck() {
        when(gameRepository.existsByPlayer1IdAndPhaseIn(any(), any())).thenReturn(false);
        when(gameRepository.existsByPlayer2IdAndPhaseIn(any(), any())).thenReturn(false);
        doThrow(new InvalidDeckException("Deck must contain exactly 60 cards"))
                .when(deckValidator).validate(any());

        assertThrows(InvalidDeckException.class,
                () -> gameService.joinGame("game1", "user2", "deck2"));
    }

    @Test
    void joinGame_allowsNullDeckId() {
        when(gameRepository.existsByPlayer1IdAndPhaseIn(any(), any())).thenReturn(false);
        when(gameRepository.existsByPlayer2IdAndPhaseIn(any(), any())).thenReturn(false);

        assertDoesNotThrow(() -> gameService.joinGame("game1", "user2", null));

        verify(deckValidator, never()).validate(any());
    }

    @Test
    void setDeck_validatesDeckContent() {
        gameService.setDeck("game1", "player1", "deck2");

        verify(deckValidator).validate(any());
    }

    @Test
    void setDeck_rejectsInvalidDeck() {
        doThrow(new InvalidDeckException("Deck must contain at least 1 Basic Pokemon card"))
                .when(deckValidator).validate(any());

        assertThrows(InvalidDeckException.class,
                () -> gameService.setDeck("game1", "player1", "deck2"));
    }

    @Test
    void joinGame_skipsValidationForBlankDeckId() {
        when(gameRepository.existsByPlayer1IdAndPhaseIn(any(), any())).thenReturn(false);
        when(gameRepository.existsByPlayer2IdAndPhaseIn(any(), any())).thenReturn(false);

        gameService.joinGame("game1", "user2", "");

        verify(deckValidator, never()).validate(any());
    }
}
