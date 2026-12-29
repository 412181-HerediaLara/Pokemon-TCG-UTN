package ar.edu.utn.frc.tup.piii.services.game;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PokemonSwitchServiceTest {

    // TODO: @Mock all dependencies of PokemonSwitchService (MoveValidator, PlayerStateJpaRepository, GameService, etc.)
    // TODO: @InjectMocks PokemonSwitchService pokemonSwitchService;

    // TODO: @BeforeEach setUp() — build GameStateEntity, two PlayerStateEntity with active Pokémon and bench Pokémon

    @Test
    void retreat_success() {
        // TODO: set up attacker with active Pokémon having enough energy for retreat cost
        // TODO: set up a bench Pokémon as the retreat target
        // TODO: stub playerRepository and gameService.enrichAndReturn
        // TODO: call pokemonSwitchService.retreat(game, userId, benchTargetId)
        // TODO: assert the former active Pokémon is now on the bench
        // TODO: assert the bench target is now the active Pokémon
        // TODO: assert retreatUsedThisTurn flag is set to true
    }

    @Test
    void retreat_failsWhenParalyzed() {
        // TODO: set activePokemon.setStatusConditions(List.of(CardState.PARALYZED))
        // TODO: stub playerRepository
        // TODO: assert assertThrows(InvalidMoveException.class, ...) with message containing "Paralyzed"
        // NOTE: This validates Fix 1 (MoveValidator.validateRetreat now checks PARALYZED)
    }

    @Test
    void retreat_failsWhenNoBench() {
        // TODO: set up player with activePokemon but empty bench
        // TODO: stub playerRepository
        // TODO: assert assertThrows(InvalidMoveException.class, ...) with message about bench
    }

    @Test
    void retreat_failsWhenInsufficientEnergy() {
        // TODO: set activePokemon.setAttachedEnergyCount(0) but retreat cost = 2
        // TODO: stub playerRepository
        // TODO: assert assertThrows(InvalidMoveException.class, ...) with message about resources
    }

    @Test
    void retreat_failsWhenAlreadyRetreatedThisTurn() {
        // TODO: set player.setRetreatUsedThisTurn(true)
        // TODO: stub playerRepository
        // TODO: assert assertThrows(InvalidMoveException.class, ...) — can only retreat once per turn
    }

    @Test
    void promoteBench_success() {
        // TODO: set up player with null activePokemon (active was just KO'd) and at least 1 bench Pokémon
        // TODO: stub playerRepository and gameService.enrichAndReturn
        // TODO: call pokemonSwitchService.promoteBench(game, userId, benchInstanceId)
        // TODO: assert the bench Pokémon is now the active Pokémon
        // TODO: assert the bench is now one Pokémon smaller
    }

    @Test
    void promoteBench_failsWhenBenchEmpty() {
        // TODO: set player.setBench(new ArrayList<>())
        // TODO: stub playerRepository
        // TODO: assert assertThrows(InvalidMoveException.class, ...)
    }

    @Test
    void placePokemon_onBench() {
        // TODO: call the method that places a Basic Pokémon from hand onto bench
        // TODO: assert the Pokémon appears in player.getBench()
        // TODO: assert the Pokémon is removed from player.getHand()
    }

    @Test
    void placePokemon_failsWhenBenchFull() {
        // TODO: fill player.getBench() with 5 Pokémon (MAX_BENCH_SIZE)
        // TODO: assert assertThrows(InvalidMoveException.class, ...) when trying to add a 6th
    }
}
