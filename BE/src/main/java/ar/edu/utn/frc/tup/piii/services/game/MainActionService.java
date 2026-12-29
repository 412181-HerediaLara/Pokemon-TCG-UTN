package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.*;
import ar.edu.utn.frc.tup.piii.domains.enums.CardZone;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.dtos.common.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import ar.edu.utn.frc.tup.piii.services.effects.TrainerEffectRegistry;
import ar.edu.utn.frc.tup.piii.services.effects.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.services.validation.MoveValidator;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * SPEC-GAME-005
 * Service for MAIN_ACTION phase interactive execution.
 * Methods: playBasicPokemon(), attachEnergy(), evolvePokemon(), playTrainerCard(), declareAttack()
 * Validates each action via MoveValidator before mutating state.
 */
@AllArgsConstructor
@Service
public class MainActionService {

    private final GameJpaRepository gameRepository;
    private final PlayerStateJpaRepository playerStateRepository;
    private final MoveValidator moveValidator;
    private final CardService cardService;
    private final GenericMapper genericMapper;
    private final VictoryConditionService victoryConditionService;
    private final TrainerEffectRegistry trainerEffectRegistry;
    private final GameService gameService;

    @Transactional
    public GameStateDTO playBasicPokemon(GameStateEntity game, String userId, String cardId, String targetInstanceId) {
        PlayerStateEntity player = getPlayerState(userId);

        ActiveCardEntity cardInHand = findCardInHand(player, cardId);
        String staticCardId = cardInHand.getStaticCardId();

        CardDTO cardDef = cardService.getCardById(staticCardId)
                .orElseThrow(() -> new InvalidMoveException("Carta no encontrada: " + staticCardId));
        if (!"POKEMON".equalsIgnoreCase(cardDef.getSupertype())) {
            throw new InvalidMoveException("La carta " + staticCardId + " no es un Pokemon");
        }

        boolean toActive = (targetInstanceId == null || targetInstanceId.isBlank());
        moveValidator.validatePlayBasicPokemon(game, player, cardDef.getStage(), toActive);

        if (toActive) {
            cardInHand.setZone(CardZone.ACTIVE);
            player.setActivePokemon(cardInHand);
        } else {
            cardInHand.setZone(CardZone.BENCH);
            player.getBench().add(cardInHand);
        }
        player.getHand().remove(cardInHand);
        player.setHasPlacedPokemon(true);

        playerStateRepository.save(player);
        gameRepository.save(game);
        return gameService.enrichAndReturn(game);
    }

    @Transactional
    public GameStateDTO attachEnergy(GameStateEntity game, String userId,
                                     String cardId, String targetInstanceId) {
        PlayerStateEntity player = getPlayerState(userId);

        moveValidator.validateAttachEnergy(player);

        ActiveCardEntity energyInHand = findCardInHand(player, cardId);
        String staticCardId = energyInHand.getStaticCardId();

        CardDTO cardDef = cardService.getCardById(staticCardId)
                .orElseThrow(() -> new InvalidMoveException("Carta no encontrada: " + staticCardId));
        if (!"ENERGY".equalsIgnoreCase(cardDef.getSupertype())) {
            throw new InvalidMoveException("La carta " + staticCardId + " no es una Energía");
        }

        ActiveCardEntity target = findActiveCardByInstanceId(player, targetInstanceId);

        target.setAttachedEnergyCount(target.getAttachedEnergyCount() + 1);
        String energyTypeToAttach = resolveEnergyTypeForAttachment(cardDef);
        if (target.getAttachedEnergyTypes() == null) {
            target.setAttachedEnergyTypes(new ArrayList<>());
        }
        target.getAttachedEnergyTypes().add(energyTypeToAttach);
        energyInHand.setZone(CardZone.DISCARD);
        player.getHand().remove(energyInHand);
        if (cardService.isBasicEnergy(staticCardId)) {
            player.getDiscardPile().add(staticCardId);
        }

        player.setEnergyAttachedThisTurn(true);

        playerStateRepository.save(player);
        gameRepository.save(game);
        return gameService.enrichAndReturn(game);
    }

    @Transactional
    public GameStateDTO evolvePokemon(GameStateEntity game, String userId,
                                      String cardId, String targetInstanceId) {
        PlayerStateEntity player = getPlayerState(userId);

        ActiveCardEntity evolutionInHand = findCardInHand(player, cardId);
        String staticCardId = evolutionInHand.getStaticCardId();

        CardDTO cardDef = cardService.getCardById(staticCardId)
                .orElseThrow(() -> new InvalidMoveException("Carta no encontrada: " + staticCardId));
        if (!"POKEMON".equalsIgnoreCase(cardDef.getSupertype())) {
            throw new InvalidMoveException("La carta " + staticCardId + " no es un Pokemon");
        }

        ActiveCardEntity target = findActiveCardByInstanceId(player, targetInstanceId);

        CardDTO targetCardDef = cardService.getCardById(target.getStaticCardId())
                .orElseThrow(() -> new InvalidMoveException("Target Pokémon definition not found: " + target.getStaticCardId()));
        String targetStage = targetCardDef.getStage();
        String evolutionStage = cardDef.getStage();
        if ("Stage 1".equalsIgnoreCase(evolutionStage) && !"BASIC".equalsIgnoreCase(targetStage)) {
            throw new InvalidMoveException("A Stage 1 Pokémon can only evolve from a Basic Pokémon.");
        }
        if ("Stage 2".equalsIgnoreCase(evolutionStage) && !"Stage 1".equalsIgnoreCase(targetStage)) {
            throw new InvalidMoveException("A Stage 2 Pokémon can only evolve from a Stage 1 Pokémon.");
        }

        moveValidator.validateEvolve(game, target, cardDef.getStage());

        if (target.getEvolutionChainCardIds() == null) {
            target.setEvolutionChainCardIds(new ArrayList<>());
        }
        target.getEvolutionChainCardIds().add(target.getStaticCardId());
        target.setStaticCardId(staticCardId);
        if (target.getStatusConditions() != null) {
            target.getStatusConditions().clear();
        }

        evolutionInHand.setZone(CardZone.DISCARD);
        player.getHand().remove(evolutionInHand);

        playerStateRepository.save(player);
        gameRepository.save(game);
        return gameService.enrichAndReturn(game);
    }

    @Transactional
    public GameStateDTO playTrainerCard(GameStateEntity game, String userId, String cardId) {
        PlayerStateEntity player = getPlayerState(userId);

        ActiveCardEntity cardInHand = findCardInHand(player, cardId);
        String staticCardId = cardInHand.getStaticCardId();

        CardDTO cardDef = cardService.getCardById(staticCardId)
                .orElseThrow(() -> new InvalidMoveException("Carta no encontrada: " + staticCardId));
        if (!"TRAINER".equalsIgnoreCase(cardDef.getSupertype())) {
            throw new InvalidMoveException("La carta " + staticCardId + " no es un Trainer");
        }

        boolean isSupporter = "SUPPORTER".equalsIgnoreCase(cardDef.getEffectType());
        boolean isStadium = "STADIUM".equalsIgnoreCase(cardDef.getEffectType());

        moveValidator.validateTrainerCard(player, isSupporter);
        if (isStadium && player.isStadiumPlayedThisTurn()) {
            throw new InvalidMoveException("Ya jugaste un Estadio este turno.");
        }

        TrainerEffectStrategy strategy = trainerEffectRegistry.getStrategy(cardDef);
        strategy.apply(game, player, cardInHand, cardDef);

        if (isStadium) {
            player.setStadiumPlayedThisTurn(true);
        }
        playerStateRepository.save(player);
        gameRepository.save(game);
        return gameService.enrichAndReturn(game);
    }

    @Transactional
    public GameStateDTO playTool(GameStateEntity game, String userId,
                                 String cardId, String targetInstanceId) {
        PlayerStateEntity player = getPlayerState(userId);

        ActiveCardEntity toolInHand = findCardInHand(player, cardId);
        String staticCardId = toolInHand.getStaticCardId();

        CardDTO cardDef = cardService.getCardById(staticCardId)
                .orElseThrow(() -> new InvalidMoveException("Carta no encontrada: " + staticCardId));
        if (!"TRAINER".equalsIgnoreCase(cardDef.getSupertype())) {
            throw new InvalidMoveException("La carta " + staticCardId + " no es un Trainer");
        }
        if (!"TOOL".equalsIgnoreCase(cardDef.getEffectType())) {
            throw new InvalidMoveException("La carta " + staticCardId + " no es una Herramienta Pokémon");
        }

        ActiveCardEntity target = findActiveCardByInstanceId(player, targetInstanceId);

        moveValidator.validateToolPlay(player, target);

        toolInHand.setZone(CardZone.DISCARD);
        player.getHand().remove(toolInHand);
        target.setAttachedToolId(toolInHand.getInstanceId());

        playerStateRepository.save(player);
        gameRepository.save(game);
        return gameService.enrichAndReturn(game);
    }

    @Transactional
    public GameStateDTO declareAttack(GameStateEntity game, String userId, int attackIndex) {
        PlayerStateEntity player = getPlayerState(userId);
        ActiveCardEntity active = player.getActivePokemon();

        if (active == null) {
            throw new InvalidMoveException("No hay Pokémon activo para atacar");
        }

        CardDTO cardDef = cardService.getCardById(active.getStaticCardId())
                .orElseThrow(() -> new InvalidMoveException("Carta no encontrada: " + active.getStaticCardId()));
        if (!"POKEMON".equalsIgnoreCase(cardDef.getSupertype())) {
            throw new InvalidMoveException("El Pokémon activo no tiene una definición estática válida");
        }

        List<AttackDTO> attacks = cardDef.getAttacks();
        if (attacks == null || attackIndex < 0 || attackIndex >= attacks.size()) {
            throw new InvalidMoveException("Índice de ataque inválido: " + attackIndex);
        }

        int requiredEnergy = attacks.get(attackIndex).getEnergyCost()
                .values().stream()
                .mapToInt(Integer::intValue)
                .sum();

        moveValidator.validateAttack(active, requiredEnergy);

        game.setTurnPhase(TurnPhase.ATTACK_EXECUTION);

        gameRepository.save(game);
        return gameService.enrichAndReturn(game);
    }

    private PlayerStateEntity getPlayerState(String userId) {
        return playerStateRepository.findByUserId(userId)
                .orElseThrow(() -> new GameNotFoundException(
                        "Estado de jugador no encontrado para userId: " + userId));
    }

    private ActiveCardEntity findCardInHand(PlayerStateEntity player, String instanceId) {
        return player.getHand().stream()
                .filter(c -> c.getInstanceId().equals(instanceId))
                .findFirst()
                .orElseThrow(() -> new InvalidMoveException(
                        "Carta con instanceId " + instanceId + " no encontrada en la mano del jugador"));
    }

   private ActiveCardEntity findActiveCardByInstanceId(PlayerStateEntity player, String instanceId) {
        if (player.getActivePokemon() != null
                && player.getActivePokemon().getInstanceId().equals(instanceId)) {
            return player.getActivePokemon();
        }
        return player.getBench().stream()
                .filter(c -> c.getInstanceId().equals(instanceId))
                .findFirst()
                .orElseThrow(() -> new InvalidMoveException(
                        "Carta con instanceId " + instanceId + " no encontrada en banca ni en activo"));
    }

    private String resolveEnergyTypeForAttachment(CardDTO cardDef) {
        String energyType = cardDef.getEnergyType();
        if (energyType != null && !energyType.isBlank()) {
            return energyType.toUpperCase();
        }
        // Fallback: infer basic energy type from card name when DB field is null
        if (cardDef.getName() != null) {
            String nameLower = cardDef.getName().toLowerCase();
            if (nameLower.contains("lightning") || nameLower.contains("electric")) return "LIGHTNING";
            if (nameLower.contains("fire"))     return "FIRE";
            if (nameLower.contains("water"))    return "WATER";
            if (nameLower.contains("grass"))    return "GRASS";
            if (nameLower.contains("psychic"))  return "PSYCHIC";
            if (nameLower.contains("fighting")) return "FIGHTING";
            if (nameLower.contains("metal"))    return "METAL";
            if (nameLower.contains("darkness") || nameLower.contains("dark")) return "DARK";
            if (nameLower.contains("fairy"))    return "FAIRY";
        }
        return "COLORLESS";
    }
}
