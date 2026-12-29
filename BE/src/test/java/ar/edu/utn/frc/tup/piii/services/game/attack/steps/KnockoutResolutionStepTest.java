package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardZone;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.model.DamageResult;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import ar.edu.utn.frc.tup.piii.services.game.VictoryConditionService;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.websockets.broadcast.GameBroadcastManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KnockoutResolutionStepTest {

    @Mock
    private PlayerStateJpaRepository playerRepository;

    @Mock
    private CardService cardService;

    @Mock
    private VictoryConditionService victoryConditionService;

    @Mock
    private GameBroadcastManager broadcastManager;

    @InjectMocks
    private KnockoutResolutionStep step;

    private GameStateEntity game;
    private ActiveCardEntity attacker;
    private ActiveCardEntity defender;
    private PlayerStateEntity attackerState;
    private PlayerStateEntity defenderState;

    @BeforeEach
    void setUp() {
        game = new GameStateEntity();
        game.setGameId("game1");
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setPlayer1Id("user1");
        game.setPlayer2Id("user2");

        attacker = new ActiveCardEntity();
        attacker.setInstanceId("att1");
        attacker.setStaticCardId("pikachu-1");
        attacker.setDamageCounters(0);
        attacker.setAttachedEnergyCount(3);
        attacker.setZone(CardZone.ACTIVE);

        defender = new ActiveCardEntity();
        defender.setInstanceId("def1");
        defender.setStaticCardId("squirtle-1");
        defender.setDamageCounters(0);
        defender.setAttachedEnergyCount(2);
        defender.setZone(CardZone.ACTIVE);

        attackerState = new PlayerStateEntity();
        attackerState.setPlayerId("user1");
        attackerState.setActivePokemon(attacker);
        attackerState.setBench(new ArrayList<>());
        attackerState.setHand(new ArrayList<>());
        attackerState.setPrizeCardIds(new ArrayList<>(List.of("prize1", "prize2")));
        attackerState.setDiscardPile(new ArrayList<>());

        defenderState = new PlayerStateEntity();
        defenderState.setPlayerId("user2");
        defenderState.setActivePokemon(defender);
        defenderState.setBench(new ArrayList<>());
        defenderState.setHand(new ArrayList<>());
        defenderState.setPrizeCardIds(new ArrayList<>(List.of("prizeA")));
        defenderState.setDiscardPile(new ArrayList<>());

        lenient().when(victoryConditionService.checkSuddenDeath(anyBoolean(), anyBoolean()))
                .thenAnswer(inv -> (Boolean) inv.getArgument(0) && (Boolean) inv.getArgument(1));
    }

    private void stubCardLookup(String cardId, String name, int hp) {
        CardDTO dto = CardDTO.builder().id(cardId).name(name).hp(hp).build();
        lenient().when(cardService.getCardById(cardId)).thenReturn(Optional.of(dto));
    }

    private void stubPlayerLookups() {
        lenient().when(playerRepository.findById("user1")).thenReturn(Optional.of(attackerState));
        lenient().when(playerRepository.findById("user2")).thenReturn(Optional.of(defenderState));
    }

    private DamageResult damageResult(int damageCounters, int attackerMod) {
        return DamageResult.builder()
                .baseDamage(damageCounters * 10)
                .finalDamage(damageCounters * 10)
                .damageCounters(damageCounters)
                .attackerModifier(attackerMod)
                .defenderModifier(0)
                .appliedConditions(List.of())
                .attackerDiscardEnergy(false)
                .benchDamage(0)
                .build();
    }

    private AttackContext buildContext(DamageResult dr) {
        return AttackContext.builder()
                .game(game)
                .userId("user1")
                .opponentId("user2")
                .attackerActive(attacker)
                .defenderActive(defender)
                .damageResult(dr)
                .build();
    }

    @Test
    void setsAbortReasonWhenDamageResultIsNull() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        AttackContext context = buildContext(null);

        step.execute(context);

        assertEquals("No damage result computed", context.getAbortReason());
    }

    @Test
    void setsAbortReasonWhenZeroDamage() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        AttackContext context = buildContext(damageResult(0, 0));

        step.execute(context);

        assertEquals("Zero damage — attack ineffective", context.getAbortReason());
    }

    @Test
    void appliesDamageWhenNoKnockout() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        AttackContext context = buildContext(damageResult(4, 0));

        step.execute(context);

        assertEquals(4, defender.getDamageCounters());
        assertFalse(context.isKnockoutOccurred());
    }

    @Test
    void knockoutWhenDamageExceedsHp() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        AttackContext context = buildContext(damageResult(7, 0));

        step.execute(context);

        assertTrue(context.isKnockoutOccurred());
        assertEquals(7, defender.getDamageCounters());
    }

    @Test
    void knockoutDiscardsDefenderAndEnergies() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        AttackContext context = buildContext(damageResult(7, 0));

        step.execute(context);

        assertTrue(defenderState.getDiscardPile().contains("squirtle-1"));
        assertEquals(3, defenderState.getDiscardPile().size());
    }

    @Test
    void knockoutAwardsPrizeCard() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        AttackContext context = buildContext(damageResult(7, 0));

        step.execute(context);

        assertEquals(1, attackerState.getPrizeCardIds().size());
        assertEquals("prize2", attackerState.getPrizeCardIds().get(0));
        assertEquals(1, attackerState.getHand().size());
        assertEquals("prize1", attackerState.getHand().get(0).getStaticCardId());
    }

    @Test
    void knockoutAwardsTwoPrizesForPokemonEx() {
        CardDTO exCard = CardDTO.builder().id("mewtwo-1").name("Mewtwo-EX").hp(170).build();
        when(cardService.getCardById("mewtwo-1")).thenReturn(Optional.of(exCard));
        stubPlayerLookups();

        defender.setStaticCardId("mewtwo-1");
        attackerState.setPrizeCardIds(new ArrayList<>(List.of("p1", "p2", "p3")));

        AttackContext context = buildContext(damageResult(20, 0));

        step.execute(context);

        assertEquals(1, attackerState.getPrizeCardIds().size());
        assertEquals(2, attackerState.getHand().size());
    }

    @Test
    void knockoutPromotesFromBench() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();

        ActiveCardEntity benchPokemon = new ActiveCardEntity();
        benchPokemon.setInstanceId("bench1");
        benchPokemon.setStaticCardId("bulbasaur-1");
        benchPokemon.setZone(CardZone.BENCH);
        defenderState.setBench(new ArrayList<>(List.of(benchPokemon)));

        AttackContext context = buildContext(damageResult(7, 0));

        step.execute(context);

        assertNotNull(defenderState.getActivePokemon());
        assertEquals("bench1", defenderState.getActivePokemon().getInstanceId());
        assertEquals(CardZone.ACTIVE, defenderState.getActivePokemon().getZone());
        assertTrue(defenderState.getBench().isEmpty());
    }

    @Test
    void knockoutSetsGameFinishedOnPrizeOut() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        attackerState.setPrizeCardIds(new ArrayList<>(List.of("last")));
        ActiveCardEntity benchMon = new ActiveCardEntity();
        benchMon.setInstanceId("bench1");
        benchMon.setStaticCardId("bulbasaur-1");
        benchMon.setZone(CardZone.BENCH);
        defenderState.setBench(new ArrayList<>(List.of(benchMon)));

        AttackContext context = buildContext(damageResult(7, 0));

        step.execute(context);

        assertEquals(GamePhase.FINISHED, game.getPhase());
    }

    @Test
    void knockoutSetsGameFinishedOnBenchOut() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        defenderState.setBench(null);

        AttackContext context = buildContext(damageResult(7, 0));

        step.execute(context);

        assertEquals(GamePhase.FINISHED, game.getPhase());
    }

    @Test
    void suddenDeathWhenBothPrizeOutAndBenchOut() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        attackerState.setPrizeCardIds(new ArrayList<>(List.of("last")));
        defenderState.setBench(null);

        AttackContext context = buildContext(damageResult(7, 0));

        step.execute(context);

        assertEquals(GamePhase.SUDDEN_DEATH, game.getPhase());
    }

    @Test
    void finishesNormallyWhenOnlyPrizeOut() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        attackerState.setPrizeCardIds(new ArrayList<>(List.of("last")));
        defenderState.setBench(new ArrayList<>(List.of(new ActiveCardEntity())));

        AttackContext context = buildContext(damageResult(7, 0));

        step.execute(context);

        assertEquals(GamePhase.FINISHED, game.getPhase());
    }

    @Test
    void finishesNormallyWhenOnlyBenchOut() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        attackerState.setPrizeCardIds(new ArrayList<>(List.of("p1", "p2")));
        defenderState.setBench(null);

        AttackContext context = buildContext(damageResult(7, 0));

        step.execute(context);

        assertEquals(GamePhase.FINISHED, game.getPhase());
    }

    @Test
    void exPokemon_gives2Prizes() {
        // EX Pokémon grant 2 prize cards on KO per RF-02 rules
        CardDTO exCard = CardDTO.builder().id("mewtwo-1").name("Mewtwo-EX").hp(170).build();
        when(cardService.getCardById("mewtwo-1")).thenReturn(Optional.of(exCard));
        stubPlayerLookups();

        defender.setStaticCardId("mewtwo-1");
        attackerState.setPrizeCardIds(new ArrayList<>(List.of("p1", "p2", "p3")));

        // 200 damage > 170 HP → KO
        AttackContext context = buildContext(damageResult(20, 0));

        step.execute(context);

        // 2 prize cards removed, 1 remaining
        assertEquals(1, attackerState.getPrizeCardIds().size());
        assertEquals(2, attackerState.getHand().size());
    }

    @Test
    void noKnockout_whenHpAboveZero() {
        // HP=100, damageCounters=5 → 50 damage < 100 HP → no KO
        stubCardLookup("squirtle-1", "Squirtle", 100);
        stubPlayerLookups();
        AttackContext context = buildContext(damageResult(5, 0));

        step.execute(context);

        assertNotEquals(GamePhase.FINISHED, game.getPhase());
        // No prize cards taken from attacker
        assertEquals(2, attackerState.getPrizeCardIds().size());
    }

    @Test
    void noKnockout_whenDamageBelowHp_phaseUnchanged() {
        stubCardLookup("squirtle-1", "Squirtle", 100);
        stubPlayerLookups();
        defender.setDamageCounters(0);
        AttackContext context = buildContext(damageResult(5, 0));

        step.execute(context);

        assertEquals(GamePhase.ACTIVE_PLAY, game.getPhase());
        assertEquals(2, attackerState.getPrizeCardIds().size());
    }

    @Test
    void resolveKnockout_discardPileNull_initialized() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        defenderState.setDiscardPile(null);

        AttackContext context = buildContext(damageResult(7, 0));
        step.execute(context);

        assertNotNull(defenderState.getDiscardPile());
        assertTrue(defenderState.getDiscardPile().contains("squirtle-1"));
    }

    @Test
    void resolveKnockout_handNull_initialized() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        attackerState.setHand(null);

        AttackContext context = buildContext(damageResult(7, 0));
        step.execute(context);

        assertNotNull(attackerState.getHand());
    }

    @Test
    void promoteFromBench_nullBench_doesNothing() {
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        defenderState.setBench(null);

        AttackContext context = buildContext(damageResult(7, 0));
        step.execute(context);

        assertNull(defenderState.getActivePokemon());
    }

    @Test
    void knockout_benchEmpty_setsVictoryCondition() {
        // When the active Pokémon is KO'd and bench is empty, the owner loses immediately
        stubCardLookup("squirtle-1", "Squirtle", 60);
        stubPlayerLookups();
        defenderState.setBench(new ArrayList<>());

        // 70 damage > 60 HP → KO
        AttackContext context = buildContext(damageResult(7, 0));

        step.execute(context);

        assertEquals(GamePhase.FINISHED, game.getPhase());
    }
}
