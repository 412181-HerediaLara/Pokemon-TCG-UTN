package ar.edu.utn.frc.tup.piii.services.game.attack;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import ar.edu.utn.frc.tup.piii.services.game.GameService;
import ar.edu.utn.frc.tup.piii.services.game.TurnService;
import ar.edu.utn.frc.tup.piii.services.validation.MoveValidator;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AttackPipeline {

    private final AttackStep firstStep;
    private final MoveValidator moveValidator;
    private final TurnService turnService;
    private final PlayerStateJpaRepository playerRepository;
    private final CardService cardService;
    private final GenericMapper genericMapper;
    private final GameService gameService;

    public AttackPipeline(List<AttackStep> steps,
                          MoveValidator moveValidator,
                          TurnService turnService,
                          PlayerStateJpaRepository playerRepository,
                          CardService cardService,
                          GenericMapper genericMapper,
                          GameService gameService) {
        for (int i = 0; i < steps.size() - 1; i++) {
            steps.get(i).setNext(steps.get(i + 1));
        }
        this.firstStep = steps.isEmpty() ? null : steps.get(0);
        this.moveValidator = moveValidator;
        this.turnService = turnService;
        this.playerRepository = playerRepository;
        this.cardService = cardService;
        this.genericMapper = genericMapper;
        this.gameService = gameService;
    }

    public AttackContext execute(AttackContext context) {
        if (firstStep != null) {
            firstStep.execute(context);
        }
        return context;
    }

    @Transactional
    public GameStateDTO executeFull(GameStateEntity game, String userId, int attackIndex) {
        if (game == null) {
            throw new InvalidMoveException("Game state cannot be null");
        }
        if (game.getPhase() != GamePhase.ACTIVE_PLAY) {
            throw new InvalidMoveException("Cannot attack during phase: " + game.getPhase());
        }
        if (game.getTurnPhase() != TurnPhase.MAIN_ACTION) {
            throw new InvalidMoveException("Cannot attack during turn phase: " + game.getTurnPhase());
        }

        moveValidator.validateTurnOwnership(game, userId);

        PlayerStateEntity attackerState = playerRepository.findById(userId)
                .orElseThrow(() -> new InvalidMoveException("Attacker state not found: " + userId));

        if (!attackerState.isFirstTurnPlayed()) {
            throw new InvalidMoveException("Cannot attack on your first turn");
        }

        ActiveCardEntity activeAttacker = attackerState.getActivePokemon();
        if (activeAttacker != null && activeAttacker.getStatusConditions() != null) {
            if (activeAttacker.getStatusConditions().contains(CardState.ASLEEP)) {
                throw new InvalidMoveException("Cannot attack: Active Pokémon is Asleep.");
            }
            if (activeAttacker.getStatusConditions().contains(CardState.PARALYZED)) {
                throw new InvalidMoveException("Cannot attack: Active Pokémon is Paralyzed.");
            }
        }

        game.setTurnPhase(TurnPhase.ATTACK_EXECUTION);

        String opponentId = getOpponentId(game, userId);

        PlayerStateEntity defenderState = playerRepository.findById(opponentId)
                .orElseThrow(() -> new InvalidMoveException("Defender state not found: " + opponentId));

        AttackEntity attack = lookupAttack(attackerState.getActivePokemon(), attackIndex);

        moveValidator.validateEnergyCost(activeAttacker, attack.getEnergyCost());

        AttackContext context = AttackContext.builder()
                .game(game)
                .userId(userId)
                .opponentId(opponentId)
                .attackerActive(attackerState.getActivePokemon())
                .defenderActive(defenderState.getActivePokemon())
                .attack(attack)
                .build();

        execute(context);

        if (context.getAbortReason() != null) {
            throw new InvalidMoveException("No se puede atacar");
        }
        if (game.getPhase() == GamePhase.SUDDEN_DEATH) {
            gameService.handleSuddenDeath(game);
        } else if (game.getPhase() != GamePhase.FINISHED) {
            turnService.executeBetweenTurns(game);
        }

        return gameService.enrichAndReturn(game);
    }

    private AttackEntity lookupAttack(ActiveCardEntity attacker, int attackIndex) {
        if (attacker == null) {
            throw new InvalidMoveException("You have no Active Pokemon to attack with");
        }
        var cardOpt = cardService.getCardById(attacker.getStaticCardId());
        if (cardOpt.isEmpty()) {
            throw new InvalidMoveException("Card not found: " + attacker.getStaticCardId());
        }
        var dto = cardOpt.get();
        var attacks = dto.getAttacks();
        if (attacks == null || attackIndex < 0 || attackIndex >= attacks.size()) {
            throw new InvalidMoveException("Invalid attack index: " + attackIndex);
        }
        var attackDto = attacks.get(attackIndex);
        AttackEntity entity = new AttackEntity();
        entity.setName(attackDto.getName());
        entity.setBaseDamage(attackDto.getBaseDamage());
        entity.setText(attackDto.getText());
        entity.setEnergyCost(attackDto.getEnergyCost());
        return entity;
    }

    private String getOpponentId(GameStateEntity game, String userId) {
        if (userId.equals(game.getPlayer1Id())) {
            return game.getPlayer2Id();
        }
        return game.getPlayer1Id();
    }
}
