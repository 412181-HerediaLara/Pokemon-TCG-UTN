package ar.edu.utn.frc.tup.piii.websockets.filter;

import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.dtos.common.ActiveCardDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.PlayerStateDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class FogOfWarFilterTest {

    private FogOfWarFilter filter;
    private GameStateDTO state;
    private PlayerStateDTO player1;
    private PlayerStateDTO player2;

    @BeforeEach
    void setUp() {
        filter = new FogOfWarFilter();

        player1 = PlayerStateDTO.builder()
                .playerId("p1")
                .userId("user1")
                .hand(List.of(
                        ActiveCardDTO.builder().instanceId("h1").staticCardId("card1").damageCounters(0).build()
                ))
                .deckCardIds(List.of("d1", "d2"))
                .prizeCardIds(List.of("pz1", "pz2"))
                .activePokemon(ActiveCardDTO.builder().instanceId("a1").staticCardId("active1").damageCounters(30).build())
                .bench(List.of(
                        ActiveCardDTO.builder().instanceId("b1").staticCardId("bench1").damageCounters(10).build()
                ))
                .build();

        player2 = PlayerStateDTO.builder()
                .playerId("p2")
                .userId("user2")
                .hand(List.of(
                        ActiveCardDTO.builder().instanceId("h2").staticCardId("card2").damageCounters(0).build()
                ))
                .deckCardIds(List.of("d3", "d4"))
                .prizeCardIds(List.of("pz3"))
                .activePokemon(ActiveCardDTO.builder().instanceId("a2").staticCardId("active2").damageCounters(50).build())
                .bench(List.of(
                        ActiveCardDTO.builder().instanceId("b2").staticCardId("bench2").damageCounters(20).build()
                ))
                .build();

        state = GameStateDTO.builder()
                .gameId("game1")
                .phase(GamePhase.ACTIVE_PLAY)
                .turnPhase(TurnPhase.MAIN_ACTION)
                .turnPlayerId("user1")
                .players(Map.of("p1", player1, "p2", player2))
                .build();
    }

    @Test
    void filterForPlayer_nullState_returnsNull() {
        assertNull(filter.filterForPlayer(null, "p1"));
    }

    @Test
    void filterForPlayer_nullPlayers_returnsNull() {
        GameStateDTO s = GameStateDTO.builder().gameId("g1").build();
        GameStateDTO result = filter.filterForPlayer(s, "p1");
        assertNotNull(result);
        assertNull(result.getPlayers());
    }

    @Test
    void filterForPlayer_ownPlayer_seesFullState() {
        GameStateDTO result = filter.filterForPlayer(state, "p1");

        PlayerStateDTO ownState = result.getPlayers().get("p1");
        assertNotNull(ownState);
        assertNotNull(ownState.getHand());
        assertEquals("card1", ownState.getHand().get(0).getStaticCardId());
        assertNotNull(ownState.getDeckCardIds());
        assertNotNull(ownState.getPrizeCardIds());
        assertEquals("active1", ownState.getActivePokemon().getStaticCardId());
    }

    @Test
    void filterForPlayer_opponent_handMaskedExceptInstanceId() {
        GameStateDTO result = filter.filterForPlayer(state, "p1");

        PlayerStateDTO maskedOpponent = result.getPlayers().get("p2");
        assertNotNull(maskedOpponent);
        assertNotNull(maskedOpponent.getHand());
        assertEquals(1, maskedOpponent.getHand().size());
        assertEquals("h2", maskedOpponent.getHand().get(0).getInstanceId());
        assertEquals("", maskedOpponent.getHand().get(0).getStaticCardId());
        assertEquals(0, maskedOpponent.getHand().get(0).getDamageCounters());
        assertEquals(0, maskedOpponent.getHand().get(0).getAttachedEnergyCount());
        assertNotNull(maskedOpponent.getHand().get(0).getStatusConditions());
        assertTrue(maskedOpponent.getHand().get(0).getStatusConditions().isEmpty());
    }

    @Test
    void filterForPlayer_opponent_deckCardIdsNull() {
        GameStateDTO result = filter.filterForPlayer(state, "p1");
        assertNotNull(result.getPlayers().get("p2").getDeckCardIds());
        assertTrue(result.getPlayers().get("p2").getDeckCardIds().isEmpty());
    }

    @Test
    void filterForPlayer_opponent_prizeCardIdsNull() {
        GameStateDTO result = filter.filterForPlayer(state, "p1");
        assertNotNull(result.getPlayers().get("p2").getPrizeCardIds());
        assertTrue(result.getPlayers().get("p2").getPrizeCardIds().isEmpty());
    }

    @Test
    void filterForPlayer_opponent_activePokemonVisible() {
        GameStateDTO result = filter.filterForPlayer(state, "p1");
        ActiveCardDTO active = result.getPlayers().get("p2").getActivePokemon();
        assertNotNull(active);
        assertEquals("a2", active.getInstanceId());
        assertEquals("active2", active.getStaticCardId());
        assertEquals(50, active.getDamageCounters());
    }

    @Test
    void filterForPlayer_opponent_benchVisible() {
        GameStateDTO result = filter.filterForPlayer(state, "p1");
        List<ActiveCardDTO> bench = result.getPlayers().get("p2").getBench();
        assertNotNull(bench);
        assertEquals(1, bench.size());
        assertEquals("b2", bench.get(0).getInstanceId());
        assertEquals("bench2", bench.get(0).getStaticCardId());
    }

    @Test
    void filterForPlayer_opponent_ownPlayerUnchanged() {
        GameStateDTO result = filter.filterForPlayer(state, "p1");

        PlayerStateDTO ownState = result.getPlayers().get("p1");
        assertEquals("card1", ownState.getHand().get(0).getStaticCardId());
        assertEquals(0, ownState.getHand().get(0).getDamageCounters());
        assertNotNull(ownState.getDeckCardIds());
        assertEquals(2, ownState.getDeckCardIds().size());
    }
}
