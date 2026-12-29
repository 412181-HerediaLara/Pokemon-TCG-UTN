package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;

/**
 * Facade pattern interface for the Game Engine.
 * Exposes a simple internal API to the transport layer (REST/WebSocket),
 * hiding the complexity of the rule engine, turn management, and persistence.
 */
public interface IGameEngineFacade {

    GameStateDTO startGame(String gameId);

    GameStateDTO drawCard(String gameId, String userId);

    GameStateDTO playCard(String gameId, String userId, String cardId,
                          String actionType, String targetInstanceId);

    GameStateDTO declareAttack(String gameId, String userId, int attackIndex);

    GameStateDTO promoteBench(String gameId, String userId, String benchInstanceId);

    GameStateDTO retreat(String gameId, String userId, String benchTargetId);

    GameStateDTO endTurn(String gameId, String userId);

    MatchResultDTO concede(String gameId, String userId);
}
