package ar.edu.utn.frc.tup.piii.controllers.game;

import ar.edu.utn.frc.tup.piii.dtos.common.GameLogDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameLogService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/game-logs")
public class GameLogController {

    private final GameLogService gameLogService;

    public GameLogController(GameLogService gameLogService) {
        this.gameLogService = gameLogService;
    }

    @GetMapping
    public ResponseEntity<List<GameLogDTO>> getLogs(
            @RequestParam(value = "gameId", required = false) String gameId,
            @RequestParam(value = "playerId", required = false) String playerId) {

        if (gameId != null) {
            return ResponseEntity.ok(gameLogService.getLogsByGameId(gameId));
        }

        if (playerId != null) {
            return ResponseEntity.ok(gameLogService.getLogsByPlayerId(playerId));
        }

        return ResponseEntity.ok(List.of());
    }

    @GetMapping("/{id}")
    public ResponseEntity<GameLogDTO> getLogById(@PathVariable Long id) {
        GameLogDTO log = gameLogService.getLogById(id);

        if (log == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(log);
    }
}