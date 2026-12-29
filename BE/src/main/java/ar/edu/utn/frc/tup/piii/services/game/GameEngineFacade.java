package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.services.validation.MoveValidator;
import ar.edu.utn.frc.tup.piii.websockets.broadcast.GameBroadcastManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GameEngineFacade implements IGameEngineFacade {

    private final GameService gameService;
    private final TurnService turnService;
    private final AttackPipeline attackPipeline;
    private final MainActionService mainActionService;
    private final PokemonSwitchService pokemonSwitchService;
    private final MoveValidator moveValidator;
    private final GameLogService gameLogService;
    private final PlayerStateJpaRepository playerStateRepository;
    private final CardService cardService;
    private final GameBroadcastManager broadcastManager;

    public GameEngineFacade(GameService gameService,
                            TurnService turnService,
                            AttackPipeline attackPipeline,
                            MainActionService mainActionService,
                            PokemonSwitchService pokemonSwitchService,
                            MoveValidator moveValidator,
                            GameLogService gameLogService,
                            PlayerStateJpaRepository playerStateRepository,
                            CardService cardService,
                            GameBroadcastManager broadcastManager) {
        this.gameService = gameService;
        this.turnService = turnService;
        this.attackPipeline = attackPipeline;
        this.mainActionService = mainActionService;
        this.pokemonSwitchService = pokemonSwitchService;
        this.moveValidator = moveValidator;
        this.gameLogService = gameLogService;
        this.playerStateRepository = playerStateRepository;
        this.cardService = cardService;
        this.broadcastManager = broadcastManager;
    }

    public GameStateDTO startGame(String gameId) {
        GameStateEntity game = gameService.getGameEntityById(gameId);
        return turnService.startFirstTurn(game);
    }

    public GameStateDTO drawCard(String gameId, String userId) {
        GameStateEntity game = gameService.getGameEntityById(gameId);
        GameStateDTO result = turnService.executeDrawCard(game, userId);
        String desc = "Drew a card";
        gameLogService.logAction(game, userId, "DRAW_CARD", desc);
        broadcastManager.broadcastLog(gameId, desc);
        return result;
    }

    public GameStateDTO playCard(String gameId, String userId, String cardId,
                                  String actionType, String targetInstanceId) {
        GameStateEntity game = gameService.getGameEntityById(gameId);
        moveValidator.validateTurnOwnership(game, userId);
        if (game.getTurnPhase() != TurnPhase.MAIN_ACTION) {
            throw new InvalidMoveException("No se puede jugar carta en fase: " + game.getTurnPhase());
        }

        String cardName = resolveHandCardName(userId, cardId);
        String targetName = (targetInstanceId != null && !targetInstanceId.isBlank())
                ? resolveInPlayCardName(userId, targetInstanceId) : "";

        String description = switch (actionType) {
            case "PLAY_BASIC" -> "Played " + cardName + " to " + (targetInstanceId == null || targetInstanceId.isBlank() ? "Active" : "Bench");
            case "ATTACH_ENERGY" -> "Attached " + cardName + " to " + (targetName.isBlank() ? "Pokémon" : targetName);
            case "EVOLVE" -> "Evolved " + (targetName.isBlank() ? "Pokémon" : targetName) + " into " + cardName;
            case "TRAINER" -> "Played Trainer: " + cardName;
            case "ATTACH_TOOL" -> "Attached " + cardName + " to " + (targetName.isBlank() ? "Pokémon" : targetName);
            default -> "Played " + cardName;
        };

        GameStateDTO result = switch (actionType) {
            case "PLAY_BASIC" -> mainActionService.playBasicPokemon(game, userId, cardId, targetInstanceId);
            case "ATTACH_ENERGY" -> mainActionService.attachEnergy(game, userId, cardId, targetInstanceId);
            case "EVOLVE" -> mainActionService.evolvePokemon(game, userId, cardId, targetInstanceId);
            case "TRAINER" -> mainActionService.playTrainerCard(game, userId, cardId);
            case "ATTACH_TOOL" -> mainActionService.playTool(game, userId, cardId, targetInstanceId);
            default -> throw new InvalidMoveException("Unknown action type: " + actionType);
        };

        gameLogService.logAction(game, userId, actionType, description);
        broadcastManager.broadcastLog(gameId, description);
        return result;
    }

    public GameStateDTO declareAttack(String gameId, String userId, int attackIndex) {
        GameStateEntity game = gameService.getGameEntityById(gameId);
        String attackDesc = resolveAttackDescription(userId, attackIndex);
        GameStateDTO result = attackPipeline.executeFull(game, userId, attackIndex);
        gameLogService.logAction(game, userId, "ATTACK", attackDesc);
        broadcastManager.broadcastLog(gameId, attackDesc);
        return result;
    }

    public GameStateDTO promoteBench(String gameId, String userId, String benchInstanceId) {
        GameStateEntity game = gameService.getGameEntityById(gameId);
        String promotedName = resolveInPlayCardName(userId, benchInstanceId);
        String desc = "Promoted " + (promotedName.isBlank() ? "bench Pokémon" : promotedName) + " to Active";
        GameStateDTO result = pokemonSwitchService.promoteBench(game, userId, benchInstanceId);
        gameLogService.logAction(game, userId, "PROMOTE", desc);
        broadcastManager.broadcastLog(gameId, desc);
        return result;
    }

    public GameStateDTO retreat(String gameId, String userId, String benchTargetId) {
        GameStateEntity game = gameService.getGameEntityById(gameId);
        String activeName = resolveActivePokemonName(userId);
        String desc = "Retreated " + activeName;
        GameStateDTO result = pokemonSwitchService.retreat(game, userId, benchTargetId);
        gameLogService.logAction(game, userId, "RETREAT", desc);
        broadcastManager.broadcastLog(gameId, desc);
        return result;
    }

    public GameStateDTO endTurn(String gameId, String userId) {
        GameStateEntity game = gameService.getGameEntityById(gameId);
        moveValidator.validateTurnOwnership(game, userId);
        if (game.getTurnPhase() != TurnPhase.MAIN_ACTION) {
            throw new InvalidMoveException("Cannot end turn during phase: " + game.getTurnPhase());
        }
        PlayerStateEntity player = playerStateRepository.findById(userId)
                .orElseThrow(() -> new InvalidMoveException("Player state not found"));
        if (player.getActivePokemon() == null) {
            throw new InvalidMoveException("Debes colocar un Pokémon Activo antes de terminar el turno.");
        }
        GameStateDTO result = turnService.executeBetweenTurns(game);
        gameLogService.logAction(game, userId, "END_TURN", "Ended turn");
        broadcastManager.broadcastLog(gameId, "Ended turn");
        return result;
    }

    public MatchResultDTO concede(String gameId, String userId) {
        GameStateEntity game = gameService.getGameEntityById(gameId);
        gameLogService.logAction(game, userId, "CONCEDE", "Conceded the game");
        broadcastManager.broadcastLog(gameId, "Conceded the game");
        return gameService.concede(gameId, userId);
    }

    private String resolveHandCardName(String userId, String instanceId) {
        return playerStateRepository.findByUserId(userId)
                .map(p -> p.getHand().stream()
                        .filter(c -> c.getInstanceId().equals(instanceId))
                        .findFirst()
                        .flatMap(c -> cardService.getCardById(c.getStaticCardId()))
                        .map(CardDTO::getName)
                        .orElse("Unknown"))
                .orElse("Unknown");
    }

    private String resolveInPlayCardName(String userId, String instanceId) {
        return playerStateRepository.findByUserId(userId)
                .map(p -> {
                    ActiveCardEntity active = p.getActivePokemon();
                    if (active != null && active.getInstanceId().equals(instanceId)) {
                        return cardService.getCardById(active.getStaticCardId())
                                .map(CardDTO::getName).orElse("Pokémon");
                    }
                    return p.getBench().stream()
                            .filter(c -> c.getInstanceId().equals(instanceId))
                            .findFirst()
                            .flatMap(c -> cardService.getCardById(c.getStaticCardId()))
                            .map(CardDTO::getName)
                            .orElse("Pokémon");
                })
                .orElse("Pokémon");
    }

    private String resolveActivePokemonName(String userId) {
        return playerStateRepository.findByUserId(userId)
                .map(PlayerStateEntity::getActivePokemon)
                .filter(a -> a != null)
                .flatMap(a -> cardService.getCardById(a.getStaticCardId()))
                .map(CardDTO::getName)
                .orElse("Pokémon");
    }

    private String resolveAttackDescription(String userId, int attackIndex) {
        return playerStateRepository.findByUserId(userId)
                .map(PlayerStateEntity::getActivePokemon)
                .filter(a -> a != null)
                .flatMap(a -> cardService.getCardById(a.getStaticCardId()))
                .filter(c -> c.getAttacks() != null && attackIndex < c.getAttacks().size())
                .map(c -> "Used " + c.getAttacks().get(attackIndex).getName())
                .orElse("Used attack");
    }
}
