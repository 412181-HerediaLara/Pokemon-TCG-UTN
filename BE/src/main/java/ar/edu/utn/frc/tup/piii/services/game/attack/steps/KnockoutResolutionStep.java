package ar.edu.utn.frc.tup.piii.services.game.attack.steps;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardZone;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.model.DamageResult;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import ar.edu.utn.frc.tup.piii.services.game.VictoryConditionService;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackStep;
import ar.edu.utn.frc.tup.piii.utils.constants.GameConstants;
import ar.edu.utn.frc.tup.piii.websockets.broadcast.GameBroadcastManager;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.UUID;

@Component
@Order(7)
public class KnockoutResolutionStep implements AttackStep {

    private final PlayerStateJpaRepository playerRepository;
    private final CardService cardService;
    private final VictoryConditionService victoryConditionService;
    private final GameBroadcastManager broadcastManager;
    private AttackStep next;

    public KnockoutResolutionStep(PlayerStateJpaRepository playerRepository,
                                  CardService cardService,
                                  VictoryConditionService victoryConditionService,
                                  GameBroadcastManager broadcastManager) {
        this.playerRepository = playerRepository;
        this.cardService = cardService;
        this.victoryConditionService = victoryConditionService;
        this.broadcastManager = broadcastManager;
    }

    @Override
    public void setNext(AttackStep next) {
        this.next = next;
    }

    @Override
    public void execute(AttackContext context) {
        DamageResult damageResult = context.getDamageResult();
        if (damageResult == null) {
            context.setAbortReason("No damage result computed");
            return;
        }

        if (damageResult.getDamageCounters() <= 0 && damageResult.getAttackerModifier() <= 0) {
            context.setAbortReason("Zero damage — attack ineffective");
            return;
        }

        ActiveCardEntity defender = context.getDefenderActive();
        applyDamage(defender, damageResult);

        String defenderPlayerId = context.getOpponentId();
        String attackerPlayerId = context.getUserId();
        GameStateEntity game = context.getGame();

        boolean knockedOut = resolveKnockout(game, defender, defenderPlayerId, attackerPlayerId);
        context.setKnockoutOccurred(knockedOut);
    }

    private void applyDamage(ActiveCardEntity defender, DamageResult result) {
        defender.setDamageCounters(defender.getDamageCounters() + result.getDamageCounters());
    }

    private boolean resolveKnockout(GameStateEntity game, ActiveCardEntity defender,
                                    String defenderPlayerId, String attackerPlayerId) {
        CardDTO defenderCard = cardService.getCardById(defender.getStaticCardId())
                .orElseThrow(() -> new InvalidMoveException(
                        "Card not found: " + defender.getStaticCardId()));
        int hp = defenderCard.getHp() != null ? defenderCard.getHp() : 0;
        int currentDamage = defender.getDamageCounters() * GameConstants.DAMAGE_PER_COUNTER;

        if (currentDamage < hp) {
            return false;
        }

        PlayerStateEntity defenderState = playerRepository.findById(defenderPlayerId)
                .orElseThrow(() -> new InvalidMoveException("Defender state not found"));

        if (defenderState.getDiscardPile() == null) {
            defenderState.setDiscardPile(new ArrayList<>());
        }
        defenderState.getDiscardPile().add(defender.getStaticCardId());
        defender.setZone(CardZone.DISCARD);

        for (int i = 0; i < defender.getAttachedEnergyCount(); i++) {
            defenderState.getDiscardPile().add("ENERGY_" + defender.getInstanceId() + "_" + i);
        }

        defenderState.setActivePokemon(null);
        promoteFromBench(defenderState);
        broadcastManager.broadcastLog(game.getGameId(),
                (defenderCard.getName() != null ? defenderCard.getName() : "Pokémon") + " was Knocked Out!");

        PlayerStateEntity attackerState = playerRepository.findById(attackerPlayerId)
                .orElseThrow(() -> new InvalidMoveException("Attacker state not found"));

        int prizeCount = Math.min(isEx(defenderCard) ? 2 : 1,
                attackerState.getPrizeCardIds().size());
        for (int i = 0; i < prizeCount; i++) {
            if (attackerState.getPrizeCardIds() != null
                    && !attackerState.getPrizeCardIds().isEmpty()) {
                String prizeCardId = attackerState.getPrizeCardIds().remove(0);

                if (attackerState.getHand() == null) {
                    attackerState.setHand(new ArrayList<>());
                }
                ActiveCardEntity prizeCard = new ActiveCardEntity();
                prizeCard.setInstanceId(UUID.randomUUID().toString());
                prizeCard.setStaticCardId(prizeCardId);
                prizeCard.setDamageCounters(0);
                prizeCard.setAttachedEnergyCount(0);
                prizeCard.setZone(CardZone.HAND);
                attackerState.getHand().add(prizeCard);
                broadcastManager.broadcastLog(game.getGameId(), "Prize card taken!");
            }
        }

        checkVictory(game, attackerState, defenderState);
        return true;
    }

    private void promoteFromBench(PlayerStateEntity player) {
        if (player.getBench() == null || player.getBench().isEmpty()) {
            return;
        }
        ActiveCardEntity promoted = player.getBench().remove(0);
        promoted.setZone(CardZone.ACTIVE);
        player.setActivePokemon(promoted);
    }

    private void checkVictory(GameStateEntity game,
                              PlayerStateEntity attacker, PlayerStateEntity defender) {
        boolean prizeOut = attacker.getPrizeCardIds() == null
                || attacker.getPrizeCardIds().isEmpty();
        boolean benchOut = defender.getActivePokemon() == null
                && (defender.getBench() == null || defender.getBench().isEmpty());

        if (victoryConditionService.checkSuddenDeath(prizeOut, benchOut)) {
            game.setPhase(GamePhase.SUDDEN_DEATH);
        } else if (prizeOut || benchOut) {
            game.setPhase(GamePhase.FINISHED);
        }
    }

    private boolean isEx(CardDTO card) {
        return card.getName() != null && card.getName().contains("-EX");
    }
}
