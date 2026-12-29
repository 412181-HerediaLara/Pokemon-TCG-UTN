package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import org.springframework.stereotype.Service;

/**
 * SPEC-PERSISTENCE-003
 * Service for game recovery after disconnection
 * Delegates to GameService for state retrieval.
 */
@Service
public class GameRecoveryService {

    private final GameService gameService;

    public GameRecoveryService(GameService gameService) {
        this.gameService = gameService;
    }

    /**
     * Recover the current game state for a player after disconnection.
     * Validates that the player is part of the game and the game is still active.
     *
     * @param gameId the game ID
     * @param userId the user ID attempting recovery
     * @return the current game state with fog-of-war already applied
     */
    public GameStateDTO recover(String gameId, String userId) {
        GameStateEntity entity = gameService.getGameEntityById(gameId);

        if (entity.getPhase() == GamePhase.FINISHED || entity.getPhase() == GamePhase.CANCELLED) {
            throw new InvalidMoveException("Game " + gameId + " has already ended");
        }

        boolean isPlayer = userId.equals(entity.getPlayer1Id())
                || (entity.getPlayer2Id() != null && userId.equals(entity.getPlayer2Id()));
        if (!isPlayer) {
            throw new InvalidMoveException("User " + userId + " is not a participant in game " + gameId);
        }

        return gameService.getGameState(gameId);
    }

    /**
     * Verify the integrity of the game state (checks all required fields are populated).
     *
     * @param gameId the game ID to check
     * @return true if the game state is valid
     */
    public boolean validateIntegrity(String gameId) {
        GameStateEntity entity = gameService.getGameEntityById(gameId);
        return entity.getGameId() != null
                && entity.getPlayer1Id() != null
                && entity.getPhase() != null;
    }
}
