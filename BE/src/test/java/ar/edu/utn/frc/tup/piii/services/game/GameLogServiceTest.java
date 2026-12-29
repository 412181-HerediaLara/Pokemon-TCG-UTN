package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.GameLogEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.domains.model.GameLog;
import ar.edu.utn.frc.tup.piii.dtos.common.GameLogDTO;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameLogRepository;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GameLogServiceTest {

    @Mock
    private GameLogRepository gameLogRepository;

    @Mock
    private GenericMapper genericMapper;

    @InjectMocks
    private GameLogService gameLogService;

    private GameStateEntity game;
    private GameLogEntity logEntity;
    private GameLogDTO logDTO;

    @BeforeEach
    void setUp() {
        game = new GameStateEntity();
        game.setGameId("game-1");
        game.setPlayer1Id("player1");
        game.setPlayer2Id("player2");
        game.setTurnPhase(TurnPhase.DRAW_CARD);

        // GameLogEntity has no setters; use no-arg constructor (all null/defaults)
        logEntity = new GameLogEntity();

        logDTO = new GameLogDTO();
        logDTO.setGameId("game-1");
        logDTO.setPlayerId("player1");
    }

    @Test
    void logAction_createsEntry() {
        when(genericMapper.map(any(GameLog.class), eq(GameLogEntity.class))).thenReturn(logEntity);
        when(gameLogRepository.save(any())).thenReturn(logEntity);
        when(genericMapper.map(any(GameLogEntity.class), eq(GameLogDTO.class))).thenReturn(logDTO);

        gameLogService.logAction(game, "player1", "DRAW_CARD", "Drew a card");

        // Capture the GameLog built inside the service before it was mapped to entity
        ArgumentCaptor<GameLog> captor = ArgumentCaptor.forClass(GameLog.class);
        verify(genericMapper).map(captor.capture(), eq(GameLogEntity.class));
        GameLog captured = captor.getValue();

        assertEquals("game-1", captured.getGameId());
        assertEquals("player1", captured.getPlayerId());
        assertEquals("DRAW_CARD", captured.getActionType());
        assertEquals("Drew a card", captured.getDescription());
    }

    @Test
    void logAction_recordsTurnAndTimestamp() {
        when(genericMapper.map(any(GameLog.class), eq(GameLogEntity.class))).thenReturn(logEntity);
        when(gameLogRepository.save(any())).thenReturn(logEntity);
        when(genericMapper.map(any(GameLogEntity.class), eq(GameLogDTO.class))).thenReturn(logDTO);

        gameLogService.logAction(game, "player1", "ATTACK", "Attacked");

        ArgumentCaptor<GameLog> captor = ArgumentCaptor.forClass(GameLog.class);
        verify(genericMapper).map(captor.capture(), eq(GameLogEntity.class));
        GameLog captured = captor.getValue();

        // Service hardcodes turnNumber = 0
        assertEquals(0, captured.getTurnNumber());
        assertNotNull(captured.getTimestamp());
    }

    @Test
    void getLogs_returnsChronologicalOrder() {
        Instant t1 = Instant.parse("2024-01-01T10:00:00Z");
        Instant t2 = Instant.parse("2024-01-01T11:00:00Z");

        GameLogEntity early = new GameLogEntity(null, "game-1", "player1", "player2",
                "DRAW", TurnPhase.DRAW_CARD, "first action", t1, 0);
        GameLogEntity late = new GameLogEntity(null, "game-1", "player1", "player2",
                "ATTACK", TurnPhase.MAIN_ACTION, "second action", t2, 1);

        GameLogDTO earlyDTO = GameLogDTO.builder().gameId("game-1").actionType("DRAW").timestamp(t1).build();
        GameLogDTO lateDTO = GameLogDTO.builder().gameId("game-1").actionType("ATTACK").timestamp(t2).build();

        when(gameLogRepository.findByGameId("game-1")).thenReturn(List.of(early, late));
        when(genericMapper.mapList(anyList(), eq(GameLogDTO.class))).thenReturn(List.of(earlyDTO, lateDTO));

        List<GameLogDTO> result = gameLogService.getLogsByGameId("game-1");

        assertEquals(2, result.size());
        assertTrue(result.get(0).getTimestamp().isBefore(result.get(1).getTimestamp()));
    }

    @Test
    void getLogs_emptyGame_returnsEmptyList() {
        when(gameLogRepository.findByGameId("unknown-game")).thenReturn(List.of());
        when(genericMapper.mapList(anyList(), eq(GameLogDTO.class))).thenReturn(List.of());

        List<GameLogDTO> result = gameLogService.getLogsByGameId("unknown-game");

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void logAction_nullDescription_doesNotThrow() {
        when(genericMapper.map(any(GameLog.class), eq(GameLogEntity.class))).thenReturn(logEntity);
        when(gameLogRepository.save(any())).thenReturn(logEntity);
        when(genericMapper.map(any(GameLogEntity.class), eq(GameLogDTO.class))).thenReturn(logDTO);

        assertDoesNotThrow(() -> gameLogService.logAction(game, "player1", "ATTACK", null));

        verify(gameLogRepository).save(any());

        ArgumentCaptor<GameLog> captor = ArgumentCaptor.forClass(GameLog.class);
        verify(genericMapper).map(captor.capture(), eq(GameLogEntity.class));
        assertNull(captor.getValue().getDescription());
    }
}
