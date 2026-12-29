package ar.edu.utn.frc.tup.piii.services.game;

import java.util.Optional;

import org.springframework.stereotype.Service;

import ar.edu.utn.frc.tup.piii.domains.enums.VictoryType;
import ar.edu.utn.frc.tup.piii.domains.model.GameState;
import ar.edu.utn.frc.tup.piii.domains.model.PlayerState;

@Service
public class VictoryConditionService {

    public Optional<VictoryType> checkAfterAction(
            GameState game,
            String playerId) {

        PlayerState player = game.getPlayerById(playerId);
        PlayerState opponent = game.getOpponentOf(playerId);

        if (checkPrizeOut(player)) {
            return Optional.of(VictoryType.PRIZE_OUT);
        }

        if (checkDeckOut(player)) {
            return Optional.of(VictoryType.DECK_OUT);
        }

        if (checkBenchOut(opponent)) {
            return Optional.of(VictoryType.BENCH_OUT);
        }

        return Optional.empty();
    }

    public boolean checkPrizeOut(PlayerState player) {
        return player.getPrizeCardIds() != null
                && player.getPrizeCardIds().isEmpty();
    }

    public boolean checkDeckOut(PlayerState player) {
        return player.getDeckCardIds() != null
                && player.getDeckCardIds().isEmpty();
    }

    public boolean checkBenchOut(PlayerState player) {
        return player.getActivePokemon() == null
                && player.getBench() != null
                && player.getBench().isEmpty();
    }

    public boolean checkSuddenDeath(boolean prizeOut, boolean benchOut) {
        return prizeOut && benchOut;
    }
}