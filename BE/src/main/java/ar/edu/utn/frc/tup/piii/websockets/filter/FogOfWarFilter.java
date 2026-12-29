package ar.edu.utn.frc.tup.piii.websockets.filter;

import ar.edu.utn.frc.tup.piii.dtos.common.ActiveCardDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.PlayerStateDTO;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * SPEC-GAME_SPEC §Flujo B: La Niebla de Guerra (Fog of War)
 * Masks opponent private zones before broadcasting to each player.
 * - Own hand/bench/active: full info
 * - Opponent's hand/deckCardIds/prizeCardIds: semantic fields nulled (keep instanceId for hand)
 * - Opponent's activePokemon/bench: visible (public info)
 */
@Component
public class FogOfWarFilter {

    public GameStateDTO filterForPlayer(GameStateDTO state, String targetPlayerId) {
        if (state == null || state.getPlayers() == null) {
            return state;
        }

        GameStateDTO filtered = cloneState(state);

        for (Map.Entry<String, PlayerStateDTO> entry : filtered.getPlayers().entrySet()) {
            String playerId = entry.getKey();
            PlayerStateDTO player = entry.getValue();
            if (player == null) {
                continue;
            }
            if (!playerId.equals(targetPlayerId)) {
                maskOpponent(player);
            }
        }

        return filtered;
    }

    private void maskOpponent(PlayerStateDTO opponent) {
        opponent.setDeckCardIds(java.util.List.of());
        opponent.setPrizeCardIds(java.util.List.of());

        if (opponent.getHand() != null) {
            opponent.setHand(opponent.getHand().stream()
                    .map(this::maskCard)
                    .toList());
        }
    }

    private ActiveCardDTO maskCard(ActiveCardDTO card) {
        if (card == null) {
            return null;
        }
        return ActiveCardDTO.builder()
                .instanceId(card.getInstanceId())
                .staticCardId("")
                .damageCounters(0)
                .attachedEnergyCount(0)
                .statusConditions(java.util.List.of())
                .build();
    }

    private GameStateDTO cloneState(GameStateDTO original) {
        GameStateDTO clone = new GameStateDTO();
        clone.setGameId(original.getGameId());
        clone.setMatchCode(original.getMatchCode());
        clone.setPhase(original.getPhase());
        clone.setTurnPhase(original.getTurnPhase());
        clone.setTurnPlayerId(original.getTurnPlayerId());
        clone.setTurnExpiresAt(original.getTurnExpiresAt());
        clone.setStadium(original.getStadium());

        if (original.getPlayers() != null) {
            Map<String, PlayerStateDTO> deepClonedPlayers = new HashMap<>();
            for (Map.Entry<String, PlayerStateDTO> entry : original.getPlayers().entrySet()) {
                deepClonedPlayers.put(entry.getKey(), clonePlayerState(entry.getValue()));
            }
            clone.setPlayers(deepClonedPlayers);
        }

        return clone;
    }

    private PlayerStateDTO clonePlayerState(PlayerStateDTO original) {
        if (original == null) {
            return null;
        }
        return PlayerStateDTO.builder()
                .playerId(original.getPlayerId())
                .userId(original.getUserId())
                .activePokemon(cloneCard(original.getActivePokemon()))
                .hand(original.getHand() != null
                        ? original.getHand().stream().map(this::cloneCard).collect(Collectors.toList())
                        : null)
                .bench(original.getBench() != null
                        ? original.getBench().stream().map(this::cloneCard).collect(Collectors.toList())
                        : null)
                .deckCardIds(original.getDeckCardIds() != null
                        ? new java.util.ArrayList<>(original.getDeckCardIds())
                        : null)
                .prizeCardIds(original.getPrizeCardIds() != null
                        ? new java.util.ArrayList<>(original.getPrizeCardIds())
                        : null)
                .discardPile(original.getDiscardPile() != null
                        ? new java.util.ArrayList<>(original.getDiscardPile())
                        : null)
                .build();
    }

    private ActiveCardDTO cloneCard(ActiveCardDTO original) {
        if (original == null) {
            return null;
        }
        return ActiveCardDTO.builder()
                .instanceId(original.getInstanceId())
                .staticCardId(original.getStaticCardId())
                .damageCounters(original.getDamageCounters())
                .attachedEnergyCount(original.getAttachedEnergyCount())
                .statusConditions(original.getStatusConditions() != null
                        ? new java.util.ArrayList<>(original.getStatusConditions())
                        : null)
                .attachedToolId(original.getAttachedToolId())
                .build();
    }
}
