package ar.edu.utn.frc.tup.piii.services.validation;

import ar.edu.utn.frc.tup.piii.utils.constants.GameConstants;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * SPEC-SECURITY-002
 * Server-side validation of game moves.
 * Validates turn ownership, phase permissions, and resource availability.
 */
@Component
public class MoveValidator {

    // =========================================================================
    // MÉTODOS REQUERIDOS POR LA ESPECIFICACIÓN (SPEC-SECURITY-002)
    // =========================================================================

    /**
     * Orquestador general de validaciones (método de conveniencia o fachada).
     */
    public void validate(GameStateEntity game, String userId, String requiredPhase) {
        validateTurnOwnership(game, userId);
        validatePhasePermission(game, requiredPhase);
    }

    /**
     * Equivalente a validateIsPlayerTurn solicitado en la SPEC-SECURITY-002 como validateTurnOwnership.
     */
    public void validateTurnOwnership(GameStateEntity game, String userId) {
        if (game == null) {
            throw new InvalidMoveException("Game state cannot be null.");
        }
        if (game.getTurnPlayerId() == null || !game.getTurnPlayerId().equals(userId)) {
            throw new InvalidMoveException("Invalid move: It is not your current turn.");
        }
    }

    /**
     * Equivalente a validatePhase solicitado en la SPEC-SECURITY-002 como validatePhasePermission.
     */
    public void validatePhasePermission(GameStateEntity game, String requiredPhase) {
        if (game.getTurnPhase() == null || !game.getTurnPhase().toString().equals(requiredPhase)) {
            throw new InvalidMoveException("Action denied: This move is not allowed during the " + game.getTurnPhase() + " phase.");
        }
    }

    /**
     * Valida el coste de recursos genéricos (cumple con validateResources() de la SPEC).
     * Puede validar recursos de ataque o de retirada según el contexto.
     */
    public void validateResources(ActiveCardEntity activePokemon, int requiredResourceAmount) {
        if (activePokemon == null) {
            throw new InvalidMoveException("There is no active Pokemon assigned.");
        }
        if (activePokemon.getAttachedEnergyCount() < requiredResourceAmount) {
            throw new InvalidMoveException("Insufficient resources: " + requiredResourceAmount + " attached energy cards are required.");
        }
    }

    // =========================================================================
    // ACCIONES ESPECÍFICAS JUGADOR (MANTENIENDO TU LÓGICA EXISTENTE)
    // =========================================================================

    /**
     * Valida las condiciones para bajar un Pokémon Básico al activo o a la banca.
     */
    public void validatePlayBasicPokemon(GameStateEntity game, PlayerStateEntity player, String stage, boolean toActive) {
        if (stage == null || !GameConstants.BASIC_STAGE.equals(stage)) {
            throw new InvalidMoveException("Invalid move: You can only place a Pokemon of stage " + GameConstants.BASIC_STAGE + ".");
        }
        if (toActive) {
            if (player.getActivePokemon() != null) {
                throw new InvalidMoveException("El slot activo ya está ocupado.");
            }
        } else {
            if (player.getBench() != null && player.getBench().size() >= GameConstants.MAX_BENCH_SIZE) {
                throw new InvalidMoveException("Cannot place Pokemon: The bench has reached the maximum limit of " + GameConstants.MAX_BENCH_SIZE + ".");
            }
        }
    }

    /**
     * Valida si el jugador excede el límite de adición de energía por turno.
     */
    public void validateAttachEnergy(PlayerStateEntity player) {
        if (player.isEnergyAttachedThisTurn()) {
            throw new InvalidMoveException("Turn rule violation: You have already attached the maximum allowed"
                    + " energy card (" + GameConstants.MAX_ENERGY_PER_TURN + ") during this turn.");
        }
    }

    /**
     * Valida los limitantes de evolución sobre un Pokémon objetivo.
     */
    public void validateEvolve(GameStateEntity game, ActiveCardEntity targetInstance, String staticStageEvolution) {
        if (targetInstance == null) {
            throw new InvalidMoveException("The selected Pokemon in play is not valid for evolution.");
        }

        if (staticStageEvolution == null || GameConstants.BASIC_STAGE.equals(staticStageEvolution)) {
            throw new InvalidMoveException("The evolution card cannot be a " + GameConstants.BASIC_STAGE + " stage Pokemon.");
        }
    }

    /**
     * Valida las condiciones necesarias para ejecutar un Retiro (Retreat).
     */
    public void validateRetreat(PlayerStateEntity player, ActiveCardEntity activePokemon, int convertedRetreatCost) {
        if (activePokemon != null && activePokemon.getStatusConditions() != null
                && activePokemon.getStatusConditions().contains(CardState.PARALYZED)) {
            throw new InvalidMoveException("Cannot retreat: Active Pokémon is Paralyzed.");
        }

        // Primero reusamos la validación estructural base de recursos
        validateResources(activePokemon, convertedRetreatCost);

        // Regla: No se puede retirar si no hay un sustituto disponible en la banca
        if (player.getBench() == null || player.getBench().isEmpty()) {
            throw new InvalidMoveException("Invalid operation: You do not have any Pokemon available on the bench to swap with.");
        }
    }

    /**
     * Valida las restricciones sobre cartas de tipo Trainer Supporter.
     */
    public void validateTrainerCard(PlayerStateEntity player, boolean isSupporter) {
        if (isSupporter && player.isSupporterPlayedThisTurn()) {
            throw new InvalidMoveException("Turn rule violation: You have already played a Supporter card"
                    + " this turn (" + GameConstants.MAX_SUPPORTER_PER_TURN + ").");
        }
    }

    /**
     * Valida que se pueda equipar una herramienta a un Pokémon.
     * Regla: máximo 1 herramienta por Pokémon.
     */
    public void validateToolPlay(PlayerStateEntity player, ActiveCardEntity targetPokemon) {
        if (targetPokemon == null) {
            throw new InvalidMoveException("No se puede equipar herramienta: Pokémon objetivo no válido.");
        }
        if (targetPokemon.getAttachedToolId() != null) {
            throw new InvalidMoveException("Este Pokémon ya tiene una herramienta equipada (máximo 1).");
        }
    }

    /**
     * Valida si el Pokémon activo cumple con el coste energético de un ataque específico.
     */
    public void validateAttack(ActiveCardEntity activePokemon, int requiredEnergyCost) {
        if (activePokemon == null) {
            throw new InvalidMoveException("Cannot declare attack: There is no active Pokemon.");
        }
        if (activePokemon.getStatusConditions() != null) {
            if (activePokemon.getStatusConditions().contains(CardState.ASLEEP)) {
                throw new InvalidMoveException("Cannot attack: Active Pokémon is Asleep.");
            }
            if (activePokemon.getStatusConditions().contains(CardState.PARALYZED)) {
                throw new InvalidMoveException("Cannot attack: Active Pokémon is Paralyzed.");
            }
        }
        validateResources(activePokemon, requiredEnergyCost);
    }

    /**
     * Normalizes energy type aliases so that equivalent types (e.g. LIGHTNING / ELECTRIC,
     * DARK / DARKNESS) are treated as the same when validating attack costs.
     */
    private String normalizeEnergyType(String type) {
        if (type == null) return "COLORLESS";
        return switch (type.toUpperCase()) {
            case "ELECTRIC" -> "LIGHTNING";
            case "DARKNESS" -> "DARK";
            default -> type.toUpperCase();
        };
    }

    /**
     * Valida que el Pokémon activo tenga los tipos de energía correctos para cubrir el coste del ataque.
     * Energía COLORLESS puede ser satisfecha por cualquier tipo de energía sobrante.
     */
    public void validateEnergyCost(ActiveCardEntity activePokemon, Map<String, Integer> requiredCost) {
        if (requiredCost == null || requiredCost.isEmpty()) return;

        List<String> available = new ArrayList<>();
        if (activePokemon.getAttachedEnergyTypes() != null) {
            for (String t : activePokemon.getAttachedEnergyTypes()) {
                available.add(normalizeEnergyType(t));
            }
        }

        int colorlessRequired = 0;
        for (Map.Entry<String, Integer> entry : requiredCost.entrySet()) {
            String type = normalizeEnergyType(entry.getKey());
            int needed = entry.getValue();
            if ("COLORLESS".equals(type)) {
                colorlessRequired += needed;
                continue;
            }
            long availableCount = available.stream().filter(e -> type.equals(e)).count();
            if (availableCount < needed) {
                throw new InvalidMoveException(
                        "Not enough " + type + " energy: need " + needed + ", have " + availableCount + ".");
            }
            int toRemove = needed;
            Iterator<String> it = available.iterator();
            while (it.hasNext() && toRemove > 0) {
                if (type.equals(it.next())) {
                    it.remove();
                    toRemove--;
                }
            }
        }
        if (available.size() < colorlessRequired) {
            throw new InvalidMoveException(
                    "Not enough energy: need " + colorlessRequired + " more energy card(s) of any type.");
        }
    }
}