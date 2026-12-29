package ar.edu.utn.frc.tup.piii.services.validation;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.utils.constants.GameConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class MoveValidatorTest {

    private MoveValidator moveValidator;

    private GameStateEntity game;
    private PlayerStateEntity player;
    private ActiveCardEntity activePokemon;

    @BeforeEach
    void setUp() {
        moveValidator = new MoveValidator();

        game = new GameStateEntity();
        game.setTurnPlayerId("player1");
        game.setTurnPhase(TurnPhase.MAIN_ACTION);

        player = new PlayerStateEntity();
        player.setPlayerId("player1");
        player.setUserId("user1");
        player.setHand(new ArrayList<>());
        player.setBench(new ArrayList<>());

        activePokemon = new ActiveCardEntity();
        activePokemon.setInstanceId("instance-1");
        activePokemon.setStaticCardId("base1-1");
        activePokemon.setAttachedEnergyCount(3);
    }

    // --- validatePlayBasicPokemon ---
    @Test
    void validatePlayBasicPokemon_withValidData_passes() {
        player.setBench(new ArrayList<>());
        assertDoesNotThrow(() ->
                moveValidator.validatePlayBasicPokemon(game, player, "BASIC", false));
    }

    @Test
    void validatePlayBasicPokemon_benchFull_throwsException() {
        player.setBench(new ArrayList<>());
        for (int i = 0; i < GameConstants.MAX_BENCH_SIZE; i++) {
            player.getBench().add(new ActiveCardEntity());
        }
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validatePlayBasicPokemon(game, player, "BASIC", false));
        assertTrue(ex.getMessage().contains("bench"));
    }

    @Test
    void validatePlayBasicPokemon_nullStage_throwsException() {
        player.setBench(new ArrayList<>());
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validatePlayBasicPokemon(game, player, null, false));
        assertTrue(ex.getMessage().contains("BASIC"));
    }

    @Test
    void validatePlayBasicPokemon_nonBasicStage_throwsException() {
        player.setBench(new ArrayList<>());
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validatePlayBasicPokemon(game, player, "STAGE_1", false));
        assertTrue(ex.getMessage().contains("BASIC"));
    }

    @Test
    void validatePlayBasicPokemon_activeOccupied_throwsException() {
        player.setActivePokemon(new ActiveCardEntity());
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validatePlayBasicPokemon(game, player, "BASIC", true));
        assertTrue(ex.getMessage().contains("activo"));
    }

    @Test
    void validatePlayBasicPokemon_toActiveEmpty_passes() {
        player.setActivePokemon(null);
        assertDoesNotThrow(() ->
                moveValidator.validatePlayBasicPokemon(game, player, "BASIC", true));
    }

    // --- validateAttachEnergy ---
    @Test
    void validateAttachEnergy_notYetAttached_passes() {
        player.setEnergyAttachedThisTurn(false);
        assertDoesNotThrow(() -> moveValidator.validateAttachEnergy(player));
    }

    @Test
    void validateAttachEnergy_alreadyAttached_throwsException() {
        player.setEnergyAttachedThisTurn(true);
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateAttachEnergy(player));
        assertTrue(ex.getMessage().contains("energy"));
    }

    // --- validateEvolve ---
    @Test
    void validateEvolve_withValidTarget_passes() {
        ActiveCardEntity target = new ActiveCardEntity();
        target.setInstanceId("instance-2");
        assertDoesNotThrow(() ->
                moveValidator.validateEvolve(game, target, "STAGE_1"));
    }

    @Test
    void validateEvolve_nullTarget_throwsException() {
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateEvolve(game, null, "STAGE_1"));
        assertTrue(ex.getMessage().contains("not valid"));
    }

    @Test
    void validateEvolve_basicStageEvolution_throwsException() {
        ActiveCardEntity target = new ActiveCardEntity();
        target.setInstanceId("instance-2");
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateEvolve(game, target, "BASIC"));
        assertTrue(ex.getMessage().contains("cannot be"));
    }

    @Test
    void validateEvolve_nullStage_throwsException() {
        ActiveCardEntity target = new ActiveCardEntity();
        target.setInstanceId("instance-2");
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateEvolve(game, target, null));
        assertTrue(ex.getMessage().contains("cannot be"));
    }

    // --- validateRetreat ---
    @Test
    void validateRetreat_withValidData_passes() {
        player.setBench(new ArrayList<>());
        player.getBench().add(new ActiveCardEntity());
        assertDoesNotThrow(() ->
                moveValidator.validateRetreat(player, activePokemon, 2));
    }

    @Test
    void validateRetreat_notEnoughEnergy_throwsException() {
        player.setBench(new ArrayList<>());
        player.getBench().add(new ActiveCardEntity());
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateRetreat(player, activePokemon, 5));
        assertTrue(ex.getMessage().contains("resources"));
    }

    @Test
    void validateRetreat_noBench_throwsException() {
        player.setBench(new ArrayList<>());
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateRetreat(player, activePokemon, 2));
        assertTrue(ex.getMessage().contains("bench"));
    }

    // --- validateTrainerCard ---
    @Test
    void validateTrainerCard_nonSupporter_passes() {
        assertDoesNotThrow(() -> moveValidator.validateTrainerCard(player, false));
    }

    @Test
    void validateTrainerCard_supporterNotYetPlayed_passes() {
        player.setSupporterPlayedThisTurn(false);
        assertDoesNotThrow(() -> moveValidator.validateTrainerCard(player, true));
    }

    @Test
    void validateTrainerCard_supporterAlreadyPlayed_throwsException() {
        player.setSupporterPlayedThisTurn(true);
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateTrainerCard(player, true));
        assertTrue(ex.getMessage().contains("Supporter"));
    }

    // --- validateAttack ---
    @Test
    void validateAttack_sufficientEnergy_passes() {
        assertDoesNotThrow(() ->
                moveValidator.validateAttack(activePokemon, 2));
    }

    @Test
    void validateAttack_insufficientEnergy_throwsException() {
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateAttack(activePokemon, 5));
        assertTrue(ex.getMessage().contains("resources"));
    }

    @Test
    void validateAttack_nullActive_throwsException() {
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateAttack(null, 2));
        assertTrue(ex.getMessage().contains("active"));
    }

    // --- validateTurnOwnership ---
    @Test
    void validateTurnOwnership_correctPlayer_passes() {
        assertDoesNotThrow(() -> moveValidator.validateTurnOwnership(game, "player1"));
    }

    @Test
    void validateTurnOwnership_nullGame_throwsException() {
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateTurnOwnership(null, "player1"));
        assertEquals("Game state cannot be null.", ex.getMessage());
    }

    @Test
    void validateTurnOwnership_wrongPlayer_throwsException() {
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateTurnOwnership(game, "player2"));
        assertTrue(ex.getMessage().contains("turn"));
    }

    // --- validatePhasePermission ---
    @Test
    void validatePhasePermission_correctPhase_passes() {
        assertDoesNotThrow(() ->
                moveValidator.validatePhasePermission(game, "MAIN_ACTION"));
    }

    @Test
    void validatePhasePermission_wrongPhase_throwsException() {
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validatePhasePermission(game, "DRAW_CARD"));
        assertTrue(ex.getMessage().contains("phase"));
    }

    // --- validateResources ---
    @Test
    void validateResources_sufficient_passes() {
        assertDoesNotThrow(() ->
                moveValidator.validateResources(activePokemon, 2));
    }

    @Test
    void validateResources_nullActive_throwsException() {
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateResources(null, 2));
        assertTrue(ex.getMessage().contains("active"));
    }

    @Test
    void validateResources_insufficient_throwsException() {
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateResources(activePokemon, 5));
        assertTrue(ex.getMessage().contains("resources"));
    }

    // --- validateRetreat: special conditions ---
    @Test
    void validateRetreat_failsWhenParalyzed() {
        activePokemon.setStatusConditions(List.of(CardState.PARALYZED));
        player.getBench().add(new ActiveCardEntity());
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateRetreat(player, activePokemon, 2));
        assertTrue(ex.getMessage().contains("Paralyzed"));
    }

    // --- validateAttack: special conditions ---
    @Test
    void validateAttack_failsWhenAsleep() {
        activePokemon.setStatusConditions(List.of(CardState.ASLEEP));
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateAttack(activePokemon, 2));
        assertTrue(ex.getMessage().contains("Asleep"));
    }

    @Test
    void validateAttack_failsWhenParalyzed() {
        activePokemon.setStatusConditions(List.of(CardState.PARALYZED));
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateAttack(activePokemon, 2));
        assertTrue(ex.getMessage().contains("Paralyzed"));
    }

    @Test
    void validateAttack_passes_whenNormalConditions() {
        activePokemon.setStatusConditions(List.of(CardState.POISONED));
        activePokemon.setAttachedEnergyCount(2);
        assertDoesNotThrow(() -> moveValidator.validateAttack(activePokemon, 2));
    }

    // --- validate (combined) ---
    @Test
    void validate_withCorrectTurnAndPhase_passes() {
        assertDoesNotThrow(() ->
                moveValidator.validate(game, "player1", "MAIN_ACTION"));
    }

    @Test
    void validate_withWrongTurn_throwsException() {
        assertThrows(InvalidMoveException.class,
                () -> moveValidator.validate(game, "player2", "MAIN_ACTION"));
    }

    @Test
    void validate_withWrongPhase_throwsException() {
        assertThrows(InvalidMoveException.class,
                () -> moveValidator.validate(game, "player1", "DRAW_CARD"));
    }

    @Test
    void validateToolPlay_nullTarget_throwsException() {
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateToolPlay(player, null));
        assertTrue(ex.getMessage().contains("no válido"));
    }

    @Test
    void validateEnergyCost_nullCost_returnsWithoutException() {
        assertDoesNotThrow(() ->
                moveValidator.validateEnergyCost(activePokemon, null));
    }

    @Test
    void validateEnergyCost_emptyCost_returnsWithoutException() {
        assertDoesNotThrow(() ->
                moveValidator.validateEnergyCost(activePokemon, new HashMap<>()));
    }

    @Test
    void validateEnergyCost_exactMatch() {
        activePokemon.setAttachedEnergyCount(3);
        activePokemon.setAttachedEnergyTypes(new ArrayList<>(List.of("FIRE", "FIRE", "FIRE")));
        Map<String, Integer> cost = new HashMap<>();
        cost.put("FIRE", 3);

        assertDoesNotThrow(() ->
                moveValidator.validateEnergyCost(activePokemon, cost));
    }

    @Test
    void validateEnergyCost_insufficientTyped_throwsException() {
        activePokemon.setAttachedEnergyCount(1);
        activePokemon.setAttachedEnergyTypes(new ArrayList<>(List.of("FIRE")));
        Map<String, Integer> cost = new HashMap<>();
        cost.put("FIRE", 2);

        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateEnergyCost(activePokemon, cost));
        assertTrue(ex.getMessage().contains("Not enough"));
    }

    @Test
    void validateEnergyCost_colorlessFallback() {
        activePokemon.setAttachedEnergyCount(3);
        activePokemon.setAttachedEnergyTypes(new ArrayList<>(List.of("FIRE", "WATER", "WATER")));
        Map<String, Integer> cost = new HashMap<>();
        cost.put("FIRE", 1);
        cost.put("COLORLESS", 2);

        assertDoesNotThrow(() ->
                moveValidator.validateEnergyCost(activePokemon, cost));
    }

    @Test
    void validateEnergyCost_insufficientColorless_throwsException() {
        activePokemon.setAttachedEnergyCount(1);
        activePokemon.setAttachedEnergyTypes(new ArrayList<>(List.of("FIRE")));
        Map<String, Integer> cost = new HashMap<>();
        cost.put("FIRE", 1);
        cost.put("COLORLESS", 2);

        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateEnergyCost(activePokemon, cost));
        assertTrue(ex.getMessage().contains("Not enough"));
    }

    @Test
    void validateEnergyCost_nullAttachedTypes_usesEmptyList() {
        activePokemon.setAttachedEnergyCount(0);
        activePokemon.setAttachedEnergyTypes(null);
        Map<String, Integer> cost = new HashMap<>();
        cost.put("FIRE", 1);

        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> moveValidator.validateEnergyCost(activePokemon, cost));
        assertTrue(ex.getMessage().contains("Not enough"));
    }
}
