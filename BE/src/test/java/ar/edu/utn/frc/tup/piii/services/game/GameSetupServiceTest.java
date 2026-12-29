package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.model.ActiveCard;
import ar.edu.utn.frc.tup.piii.domains.model.GameState;
import ar.edu.utn.frc.tup.piii.domains.model.PlayerState;
import ar.edu.utn.frc.tup.piii.domains.enums.CardZone;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.domains.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameSetupServiceTest {

    @Mock
    private CardRepository cardRepository;
    @Mock
    private DeckRepository deckRepository;
    @Mock
    private GameJpaRepository gameRepository;
    @Mock
    private PlayerStateJpaRepository playerStateRepository;

    private GameSetupService gameSetupService;

    private GameStateEntity gameEntity;
    private DeckEntity deck1;
    private DeckEntity deck2;

    @BeforeEach
    void setUp() {
        gameSetupService = new GameSetupService(cardRepository, deckRepository,
                gameRepository, playerStateRepository);

        gameEntity = new GameStateEntity();
        gameEntity.setGameId("game-1");
        gameEntity.setPlayer1Id("player1");
        gameEntity.setPlayer2Id("player2");
        gameEntity.setPlayer1DeckId("deck1");
        gameEntity.setPlayer2DeckId("deck2");
        gameEntity.setPhase(GamePhase.SETUP);

        deck1 = new DeckEntity();
        deck1.setId("deck1");
        deck1.setStaticCardIds(IntStream.range(0, 60)
                .mapToObj(i -> "card-" + i)
                .collect(Collectors.toCollection(ArrayList::new)));

        deck2 = new DeckEntity();
        deck2.setId("deck2");
        deck2.setStaticCardIds(IntStream.range(0, 60)
                .mapToObj(i -> "card-" + (100 + i))
                .collect(Collectors.toCollection(ArrayList::new)));
    }

    @Test
    void executeSETUP_normalFlow() {
        when(deckRepository.findById("deck1")).thenReturn(Optional.of(deck1));
        when(deckRepository.findById("deck2")).thenReturn(Optional.of(deck2));
        when(gameRepository.save(any(GameStateEntity.class))).thenReturn(gameEntity);

        PokemonCardEntity basicPokemon = new PokemonCardEntity();
        basicPokemon.setStage("BASIC");
        when(cardRepository.findById(anyString()))
                .thenReturn(Optional.of(basicPokemon));

        GameState result = gameSetupService.executeSETUP(gameEntity);

        assertNotNull(result);
        assertEquals("game-1", result.getGameId());
        verify(gameRepository).save(gameEntity);
        verify(playerStateRepository, times(2)).save(any());
    }

    @Test
    void executeSETUP_wrongDeckSize_throwsException() {
        deck1.setStaticCardIds(List.of("card1"));
        when(deckRepository.findById("deck1")).thenReturn(Optional.of(deck1));
        when(deckRepository.findById("deck2")).thenReturn(Optional.of(deck2));

        assertThrows(IllegalStateException.class,
                () -> gameSetupService.executeSETUP(gameEntity));
    }

    @Test
    void shuffleDeck_reordersCards() {
        List<String> original = new ArrayList<>(deck1.getStaticCardIds());
        List<String> toShuffle = new ArrayList<>(original);

        gameSetupService.shuffleDeck(toShuffle);

        assertEquals(original.size(), toShuffle.size());
        assertTrue(toShuffle.containsAll(original));
    }

    @Test
    void drawCards_normalFlow() {
        PlayerState player = new PlayerState();
        player.setPlayerId("player1");
        player.setDeckCardIds(new ArrayList<>(List.of("c1", "c2", "c3", "c4", "c5", "c6", "c7")));
        player.setHand(new ArrayList<>());

        gameSetupService.drawCards(player, 3);

        assertEquals(3, player.getHand().size());
        assertEquals(4, player.getDeckCardIds().size());
    }

    @Test
    void drawCards_notEnoughCards_throwsException() {
        PlayerState player = new PlayerState();
        player.setPlayerId("player1");
        player.setDeckCardIds(new ArrayList<>(List.of("c1")));
        player.setHand(new ArrayList<>());

        assertThrows(IllegalStateException.class,
                () -> gameSetupService.drawCards(player, 7));
    }

    @Test
    void hasBasicPokemon_returnsTrue() {
        PlayerState player = new PlayerState();
        ActiveCard pokemon = new ActiveCard();
        pokemon.setStaticCardId("base1-1");
        player.setHand(List.of(pokemon));

        PokemonCardEntity basicPokemon = new PokemonCardEntity();
        basicPokemon.setStage("BASIC");
        when(cardRepository.findById("base1-1")).thenReturn(Optional.of(basicPokemon));

        assertTrue(gameSetupService.hasBasicPokemon(player));
    }

    @Test
    void hasBasicPokemon_noBasic_returnsFalse() {
        PlayerState player = new PlayerState();
        ActiveCard pokemon = new ActiveCard();
        pokemon.setStaticCardId("base1-2");
        player.setHand(List.of(pokemon));

        PokemonCardEntity card = new PokemonCardEntity();
        card.setStage("STAGE_1");
        when(cardRepository.findById("base1-2")).thenReturn(Optional.of(card));

        assertFalse(gameSetupService.hasBasicPokemon(player));
    }

    @Test
    void hasBasicPokemon_emptyHand_returnsFalse() {
        PlayerState player = new PlayerState();
        player.setHand(new ArrayList<>());
        assertFalse(gameSetupService.hasBasicPokemon(player));
    }

    @Test
    void applyMulligan_noMulliganNeeded() {
        GameState game = new GameState();
        PlayerState p1 = new PlayerState();
        p1.setPlayerId("player1");
        p1.setDeckCardIds(new ArrayList<>(List.of("c1", "c2")));
        PlayerState p2 = new PlayerState();
        p2.setPlayerId("player2");
        p2.setDeckCardIds(new ArrayList<>(List.of("c3", "c4")));

        ActiveCard basic1 = new ActiveCard();
        basic1.setStaticCardId("base1-1");
        p1.setHand(new ArrayList<>(List.of(basic1)));
        ActiveCard basic2 = new ActiveCard();
        basic2.setStaticCardId("base1-4");
        p2.setHand(new ArrayList<>(List.of(basic2)));

        PokemonCardEntity basicPokemon = new PokemonCardEntity();
        basicPokemon.setStage("BASIC");
        when(cardRepository.findById(anyString())).thenReturn(Optional.of(basicPokemon));

        gameSetupService.applyMulligan(game, p1, p2);

        verify(cardRepository, atLeast(2)).findById(anyString());
    }

    @Test
    void applyMulligan_bothMulligan() {
        GameState game = new GameState();
        PlayerState p1 = new PlayerState();
        p1.setPlayerId("player1");
        p1.setDeckCardIds(new ArrayList<>(List.of("c1", "c2", "c3", "c4", "c5", "c6", "c7")));
        PlayerState p2 = new PlayerState();
        p2.setPlayerId("player2");
        p2.setDeckCardIds(new ArrayList<>(List.of("d1", "d2", "d3", "d4", "d5", "d6", "d7")));

        ActiveCard nonBasic = new ActiveCard();
        nonBasic.setStaticCardId("trainer1");
        p1.setHand(new ArrayList<>(List.of(nonBasic)));
        p2.setHand(new ArrayList<>(List.of(nonBasic)));

        PokemonCardEntity trainer = new PokemonCardEntity();
        trainer.setStage("TRAINER");
        PokemonCardEntity basic = new PokemonCardEntity();
        basic.setStage("BASIC");
        when(cardRepository.findById(anyString()))
                .thenReturn(Optional.of(trainer))
                .thenReturn(Optional.of(trainer))
                .thenReturn(Optional.of(basic))
                .thenReturn(Optional.of(basic));

        gameSetupService.applyMulligan(game, p1, p2);
    }

    @Test
    void placePrizeCards_normalFlow() {
        PlayerState player = new PlayerState();
        player.setPlayerId("player1");
        player.setDeckCardIds(new ArrayList<>(List.of("c1", "c2", "c3", "c4", "c5", "c6", "c7")));

        gameSetupService.placePrizeCards(player);

        assertEquals(6, player.getPrizeCardIds().size());
        assertEquals(1, player.getDeckCardIds().size());
    }

    @Test
    void placePrizeCards_notEnoughCards_throwsException() {
        PlayerState player = new PlayerState();
        player.setPlayerId("player1");
        player.setDeckCardIds(new ArrayList<>(List.of("c1")));

        assertThrows(IllegalStateException.class,
                () -> gameSetupService.placePrizeCards(player));
    }

    @Test
    void selectFirstPlayer_selectsOnePlayer() {
        GameState game = new GameState();
        game.setGameId("game-1");
        gameSetupService.selectFirstPlayer(game, "player1", "player2");

        assertNotNull(game.getTurnPlayerId());
        assertTrue(game.getTurnPlayerId().equals("player1")
                || game.getTurnPlayerId().equals("player2"));
        assertEquals(GamePhase.ACTIVE_PLAY, game.getPhase());
        assertEquals(TurnPhase.DRAW_CARD, game.getTurnPhase());
    }

    @Test
    void mulligan_multipleRounds_opponentDrawsExtra() {
        // TODO: set up a player with an initial hand of 7 non-Basic cards (all Trainer/Energy)
        // TODO: call gameSetupService.dealInitialHand() or the mulligan method
        // TODO: verify the opponent's extra draw count = number of mulligans declared
        // NOTE: Per rules, each time player A mulligans, player B may draw 1 extra card
        // TODO: assert that after N mulligans, opponent hand size = 7 + N
    }

    @Test
    void setup_bothPlayersNeedMulligan() {
        // TODO: set up both player decks with zero Basic Pokémon cards
        // TODO: stub the card lookup to return non-Basic cards
        // TODO: invoke the initial setup / hand-deal process for both players
        // TODO: assert that mulligan is resolved for both before the game proceeds
        // TODO: assert both players end up with at least 1 Basic Pokémon in their final hand
    }
}
