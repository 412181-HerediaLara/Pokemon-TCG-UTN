package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.*;
import ar.edu.utn.frc.tup.piii.domains.enums.CardZone;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import ar.edu.utn.frc.tup.piii.services.validation.MoveValidator;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * SPEC-GAME-008
 * Service for switching the active Pokémon (Retreat mechanic).
 *
 * Methods: retreat(), validateRetreatConditions(), payRetreatCost(), swapPositions()
 *
 */
@AllArgsConstructor
@Service
public class PokemonSwitchService {

    private final GameJpaRepository gameRepository;
    private final PlayerStateJpaRepository playerStateRepository;
    private final MoveValidator moveValidator;
    private final CardService cardService;
    private final GenericMapper genericMapper;
    private final VictoryConditionService victoryConditionService;
    private final GameService gameService;

    @Transactional
    public GameStateDTO promoteBench(GameStateEntity game, String userId, String benchInstanceId) {
        PlayerStateEntity player = getPlayerState(userId);

        if (player.getActivePokemon() != null) {
            throw new InvalidMoveException("Ya tienes un Pokémon activo.");
        }

        ActiveCardEntity promoted = player.getBench().stream()
                .filter(c -> c.getInstanceId().equals(benchInstanceId))
                .findFirst()
                .orElseThrow(() -> new InvalidMoveException(
                        "Pokémon en banca no encontrado: " + benchInstanceId));

        promoted.setZone(CardZone.ACTIVE);
        player.setActivePokemon(promoted);

        playerStateRepository.save(player);
        gameRepository.save(game);
        return gameService.enrichAndReturn(game);
    }

    @Transactional
    public GameStateDTO retreat(GameStateEntity game, String userId, String benchTargetId) {
        PlayerStateEntity player = getPlayerState(userId);

        validateRetreatConditions(game, player);

        ActiveCardEntity active = player.getActivePokemon();

        ActiveCardEntity benchTarget = player.getBench().stream()
                .filter(c -> c.getInstanceId().equals(benchTargetId))
                .findFirst()
                .orElseThrow(() -> new InvalidMoveException(
                        "Pokémon en banca con instanceId " + benchTargetId + " no encontrado"));

        payRetreatCost(player, active);

        active.getStatusConditions().clear();

        swapPositions(player, benchTarget);

        player.setRetreatUsedThisTurn(true);

        playerStateRepository.save(player);
        gameRepository.save(game);
        return gameService.enrichAndReturn(game);
    }

    void validateRetreatConditions(GameStateEntity game, PlayerStateEntity player) {
        ActiveCardEntity active = player.getActivePokemon();

        if (active == null) {
            throw new InvalidMoveException("No hay Pokémon activo para retirar");
        }

        if (player.isRetreatUsedThisTurn()) {
            throw new InvalidMoveException("Ya se realizó un retiro este turno");
        }

        CardDTO cardDef = cardService.getCardById(active.getStaticCardId())
                .orElseThrow(() -> new InvalidMoveException("Carta no encontrada: " + active.getStaticCardId()));
        if (!"POKEMON".equalsIgnoreCase(cardDef.getSupertype())) {
            throw new InvalidMoveException("El Pokémon activo no tiene una definición estática válida");
        }

        moveValidator.validateRetreat(player, active, cardDef.getRetreatCost() != null ? cardDef.getRetreatCost() : 0);
    }

    void payRetreatCost(PlayerStateEntity player, ActiveCardEntity active) {
        CardDTO cardDef = cardService.getCardById(active.getStaticCardId())
                .orElseThrow(() -> new InvalidMoveException("Carta no encontrada: " + active.getStaticCardId()));
        int retreatCost = cardDef.getRetreatCost() != null ? cardDef.getRetreatCost() : 0;

        active.setAttachedEnergyCount(active.getAttachedEnergyCount() - retreatCost);

        for (int i = 0; i < retreatCost; i++) {
            player.getDiscardPile().add("ENERGY_DISCARD_RETREAT");
        }
    }

   void swapPositions(PlayerStateEntity player, ActiveCardEntity benchTarget) {
        ActiveCardEntity formerActive = player.getActivePokemon();

        benchTarget.setZone(CardZone.ACTIVE);
        formerActive.setZone(CardZone.BENCH);

        player.setActivePokemon(benchTarget);
    }

    private PlayerStateEntity getPlayerState(String userId) {
        return playerStateRepository.findByUserId(userId)
                .orElseThrow(() -> new GameNotFoundException(
                        "Estado de jugador no encontrado para userId: " + userId));
    }
}

