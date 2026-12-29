package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.GameLogEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.model.GameLog;
import ar.edu.utn.frc.tup.piii.dtos.common.GameLogDTO;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameLogRepository;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class GameLogService {

    private final GameLogRepository gameLogRepository;
    private final GenericMapper genericMapper;

    public GameLogService(GameLogRepository gameLogRepository, GenericMapper genericMapper) {
        this.gameLogRepository = gameLogRepository;
        this.genericMapper = genericMapper;
    }

    @Transactional
    public GameLogDTO logAction(GameStateEntity game, String userId,
                                 String actionType, String description) {
        String opponentId = getOpponentId(game, userId);

        GameLog log = new GameLog();
        log.setGameId(game.getGameId());
        log.setPlayerId(userId);
        log.setOpponentId(opponentId);
        log.setActionType(actionType);
        log.setPhase(game.getTurnPhase());
        log.setDescription(description);
        log.setTimestamp(Instant.now());
        log.setTurnNumber(0);

        GameLogEntity entity = genericMapper.map(log, GameLogEntity.class);
        GameLogEntity saved = gameLogRepository.save(entity);
        return genericMapper.map(saved, GameLogDTO.class);
    }

    @Transactional(readOnly = true)
    public List<GameLogDTO> getLogsByGameId(String gameId) {
        return genericMapper.mapList(
                gameLogRepository.findByGameId(gameId),
                GameLogDTO.class
        );
    }

    @Transactional(readOnly = true)
    public List<GameLogDTO> getLogsByPlayerId(String playerId) {
        return genericMapper.mapList(
                gameLogRepository.findByPlayerId(playerId),
                GameLogDTO.class
        );
    }

    @Transactional(readOnly = true)
    public GameLogDTO getLogById(Long id) {
        return gameLogRepository.findById(id)
                .map(e -> genericMapper.map(e, GameLogDTO.class))
                .orElse(null);
    }

    @Transactional
    public GameLogDTO createLog(GameLogDTO dto) {
        GameLog model = genericMapper.map(dto, GameLog.class);

        if (model.getTimestamp() == null) {
            model.setTimestamp(Instant.now());
        }

        GameLogEntity entity = genericMapper.map(model, GameLogEntity.class);
        GameLogEntity saved = gameLogRepository.save(entity);

        return genericMapper.map(saved, GameLogDTO.class);
    }

    private String getOpponentId(GameStateEntity game, String userId) {
        if (userId.equals(game.getPlayer1Id())) {
            return game.getPlayer2Id();
        }
        return game.getPlayer1Id();
    }
}