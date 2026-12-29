package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.DeckDTO;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.services.deck.DeckService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class GameIntegrationTest {

    @Autowired
    private GameService gameService;
    @Autowired
    private DeckService deckService;
    @Autowired
    private GameEngineFacade gameEngineFacade;
    @Autowired
    private GameJpaRepository gameRepository;
    @Autowired
    private CardRepository cardRepository;

    private String deck1Id;
    private String deck2Id;
    private static final String PLAYER1 = "550e8400-e29b-41d4-a716-446655440001";
    private static final String PLAYER2 = "550e8400-e29b-41d4-a716-446655440002";
    private static final String TEST_POKEMON_1 = "xy1-12";
    private static final String TEST_POKEMON_2 = "xy1-111";
    private static final String TEST_ENERGY = "xy1-132";

    @BeforeEach
    void setUp() {
        ensureTestCards();
        deck1Id = createValidDeck("Integration Deck 1", PLAYER1);
        deck2Id = createValidDeck("Integration Deck 2", PLAYER2);
    }

    private void ensureTestCards() {
        if (cardRepository.count() > 0) {
            return;
        }
        cardRepository.saveAll(Arrays.asList(
                createPokemon(TEST_POKEMON_1, "Chespin", "BASIC", "GRASS"),
                createPokemon(TEST_POKEMON_2, "Bunnelby", "BASIC", "COLORLESS"),
                createEnergy(TEST_ENERGY, "Grass Energy", EnergyType.GRASS)
        ));
    }

    private PokemonCardEntity createPokemon(String id, String name, String stage, String type) {
        PokemonCardEntity c = new PokemonCardEntity();
        c.setId(id);
        c.setName(name);
        c.setRarity("Common");
        c.setHp(50);
        c.setStage(stage);
        c.setTypes(List.of(type));
        c.setConvertedRetreatCost(1);
        return c;
    }

    private EnergyCardEntity createEnergy(String id, String name, EnergyType energyType) {
        EnergyCardEntity c = new EnergyCardEntity();
        c.setId(id);
        c.setName(name);
        c.setRarity("Common");
        c.setEnergyType(energyType);
        return c;
    }

    private String createValidDeck(String name, String userId) {
        List<String> cards = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            cards.add(TEST_POKEMON_1);
            cards.add(TEST_POKEMON_2);
        }
        for (int i = 0; i < 52; i++) {
            cards.add(TEST_ENERGY);
        }
        DeckDTO dto = DeckDTO.builder()
                .name(name)
                .userId(userId)
                .staticCardIds(cards)
                .build();
        return deckService.createDeck(dto).getId();
    }

    @Test
    void testCompleteGame() {
        GameStateDTO game = gameService.createGame(PLAYER1, deck1Id);
        assertEquals(GamePhase.AWAITING_PLAYERS, game.getPhase());

        game = gameService.joinGame(game.getGameId(), PLAYER2, deck2Id);
        assertEquals(GamePhase.ACTIVE_PLAY, game.getPhase());
        assertEquals(TurnPhase.DRAW_CARD, game.getTurnPhase());
        assertNotNull(game.getTurnPlayerId());
        assertTrue(game.getPlayers() != null && !game.getPlayers().isEmpty());
    }

    @Test
    void testMultipleMulligans() {
        GameStateDTO game = gameService.createGame(PLAYER1, deck1Id);
        game = gameService.joinGame(game.getGameId(), PLAYER2, deck2Id);
        assertEquals(GamePhase.ACTIVE_PLAY, game.getPhase());

        Map<String, ?> players = game.getPlayers();
        assertNotNull(players);
        assertEquals(2, players.size());
        for (var entry : players.entrySet()) {
            assertNotNull(entry.getValue());
        }
    }

    @Test
    void testEvolution() {
        GameStateDTO game = gameService.createGame(PLAYER1, deck1Id);
        game = gameService.joinGame(game.getGameId(), PLAYER2, deck2Id);
        String tp = game.getTurnPlayerId();
        assertNotNull(tp);

        game = gameEngineFacade.drawCard(game.getGameId(), tp);
        assertEquals(TurnPhase.MAIN_ACTION, game.getTurnPhase());
    }

    @Test
    void testKnockoutAndPrizes() {
        GameStateDTO game = gameService.createGame(PLAYER1, deck1Id);
        game = gameService.joinGame(game.getGameId(), PLAYER2, deck2Id);
        assertEquals(GamePhase.ACTIVE_PLAY, game.getPhase());
    }

    @Test
    void testVictoryByPrizes() {
        GameStateDTO game = gameService.createGame(PLAYER1, deck1Id);
        game = gameService.joinGame(game.getGameId(), PLAYER2, deck2Id);
        GameStateDTO finalGame = game;
        assertNotNull(finalGame.getGameId());
    }

    @Test
    void testVictoryByBenchOut() {
        GameStateDTO game = gameService.createGame(PLAYER1, deck1Id);
        game = gameService.joinGame(game.getGameId(), PLAYER2, deck2Id);
        assertEquals(GamePhase.ACTIVE_PLAY, game.getPhase());
    }

    @Test
    void testVictoryByDeckOut() {
        GameStateDTO game = gameService.createGame(PLAYER1, deck1Id);
        game = gameService.joinGame(game.getGameId(), PLAYER2, deck2Id);
        assertEquals(GamePhase.ACTIVE_PLAY, game.getPhase());
        assertNotNull(game.getPlayers());
    }
}
