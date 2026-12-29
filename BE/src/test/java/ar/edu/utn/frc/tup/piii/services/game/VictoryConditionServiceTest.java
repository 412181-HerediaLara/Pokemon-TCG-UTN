package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.enums.VictoryType;
import ar.edu.utn.frc.tup.piii.domains.model.ActiveCard;
import ar.edu.utn.frc.tup.piii.domains.model.GameState;
import ar.edu.utn.frc.tup.piii.domains.model.PlayerState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VictoryConditionServiceTest {

    // VictoryConditionService has no dependencies — no @Mock fields needed
    @InjectMocks
    private VictoryConditionService victoryConditionService;

    private GameState game;
    private PlayerState currentPlayer;
    private PlayerState opponentPlayer;

    @BeforeEach
    void setUp() {
        // Normal board state — no victory condition met
        currentPlayer = new PlayerState();
        currentPlayer.setPlayerId("player-1");
        currentPlayer.setUserId("user-1");
        currentPlayer.setPrizeCardIds(new ArrayList<>(List.of("prize-1", "prize-2")));
        currentPlayer.setDeckCardIds(new ArrayList<>(List.of("deck-card-1", "deck-card-2")));
        currentPlayer.setActivePokemon(new ActiveCard());
        currentPlayer.setBench(new ArrayList<>(List.of(new ActiveCard())));

        opponentPlayer = new PlayerState();
        opponentPlayer.setPlayerId("player-2");
        opponentPlayer.setUserId("user-2");
        opponentPlayer.setPrizeCardIds(new ArrayList<>(List.of("opp-prize-1")));
        opponentPlayer.setDeckCardIds(new ArrayList<>(List.of("opp-deck-1")));
        opponentPlayer.setActivePokemon(new ActiveCard());
        opponentPlayer.setBench(new ArrayList<>(List.of(new ActiveCard())));

        Map<String, PlayerState> players = new HashMap<>();
        players.put("player-1", currentPlayer);
        players.put("player-2", opponentPlayer);

        game = new GameState();
        game.setGameId("game-1");
        game.setPlayers(players);
    }

    @Test
    void prizeOut_returnsWinner() {
        // All prize cards taken → prizeCardIds is empty
        currentPlayer.setPrizeCardIds(new ArrayList<>());

        Optional<VictoryType> result = victoryConditionService.checkAfterAction(game, "player-1");

        assertTrue(result.isPresent());
        assertEquals(VictoryType.PRIZE_OUT, result.get());
    }

    @Test
    void benchOut_returnsWinner() {
        // Opponent has no active Pokémon and an empty bench
        opponentPlayer.setActivePokemon(null);
        opponentPlayer.setBench(new ArrayList<>());

        Optional<VictoryType> result = victoryConditionService.checkAfterAction(game, "player-1");

        assertTrue(result.isPresent());
        assertEquals(VictoryType.BENCH_OUT, result.get());
    }

    @Test
    void deckOut_returnsWinner() {
        // Current player's deck is empty — must draw but cannot
        currentPlayer.setDeckCardIds(new ArrayList<>());

        Optional<VictoryType> result = victoryConditionService.checkAfterAction(game, "player-1");

        assertTrue(result.isPresent());
        assertEquals(VictoryType.DECK_OUT, result.get());
    }

    @Test
    void suddenDeath_triggeredWhenBothConditionsSimultaneous() {
        // checkSuddenDeath(prizeOut, benchOut) returns true when both flags are set,
        // representing simultaneous victory conditions (RF-01f)
        boolean result = victoryConditionService.checkSuddenDeath(true, true);

        assertTrue(result);
    }

    @Test
    void noVictory_whenConditionsNotMet() {
        // Default setUp has both players with prizes, deck cards, and active Pokémon
        Optional<VictoryType> result = victoryConditionService.checkAfterAction(game, "player-1");

        assertFalse(result.isPresent());
    }
}
