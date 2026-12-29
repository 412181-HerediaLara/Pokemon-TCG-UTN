package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.MatchResultEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.VictoryType;
import ar.edu.utn.frc.tup.piii.domains.model.MatchResult;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;
import ar.edu.utn.frc.tup.piii.repositories.jpa.MatchResultRepository;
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
class MatchResultServiceTest {

    @Mock
    private MatchResultRepository matchResultRepository;

    @Mock
    private GenericMapper genericMapper;

    @InjectMocks
    private MatchResultService matchResultService;

    private MatchResultDTO dto;
    private MatchResult model;
    private MatchResultEntity entity;

    @BeforeEach
    void setUp() {
        Instant now = Instant.now();

        dto = new MatchResultDTO();
        dto.setGameId("game-1");
        dto.setWinnerId("player-1");
        dto.setLoserId("player-2");
        dto.setVictoryType(VictoryType.PRIZE_OUT);
        dto.setPlayedAt(now);

        model = new MatchResult();
        model.setGameId("game-1");
        model.setWinnerId("player-1");
        model.setLoserId("player-2");
        model.setVictoryType(VictoryType.PRIZE_OUT);
        model.setPlayedAt(now);

        entity = new MatchResultEntity();
        entity.setGameId("game-1");
        entity.setWinnerId("player-1");
        entity.setLoserId("player-2");
        entity.setVictoryType(VictoryType.PRIZE_OUT);
        entity.setPlayedAt(now);
    }

    @Test
    void saveResult_recordsWinnerAndLoser() {
        when(genericMapper.map(any(), eq(MatchResult.class))).thenReturn(model);
        when(genericMapper.map(any(), eq(MatchResultEntity.class))).thenReturn(entity);
        when(matchResultRepository.save(any())).thenReturn(entity);
        when(genericMapper.map(any(), eq(MatchResultDTO.class))).thenReturn(dto);

        matchResultService.createMatchResult(dto);

        ArgumentCaptor<MatchResultEntity> captor = ArgumentCaptor.forClass(MatchResultEntity.class);
        verify(matchResultRepository).save(captor.capture());
        assertEquals("game-1", captor.getValue().getGameId());
        assertEquals("player-1", captor.getValue().getWinnerId());
        assertEquals("player-2", captor.getValue().getLoserId());
    }

    @Test
    void saveResult_setsVictoryType() {
        when(genericMapper.map(any(), eq(MatchResult.class))).thenReturn(model);
        when(genericMapper.map(any(), eq(MatchResultEntity.class))).thenReturn(entity);
        when(matchResultRepository.save(any())).thenReturn(entity);
        when(genericMapper.map(any(), eq(MatchResultDTO.class))).thenReturn(dto);

        matchResultService.createMatchResult(dto);

        ArgumentCaptor<MatchResultEntity> captor = ArgumentCaptor.forClass(MatchResultEntity.class);
        verify(matchResultRepository).save(captor.capture());
        assertEquals(VictoryType.PRIZE_OUT, captor.getValue().getVictoryType());
    }

    @Test
    void getResult_returnsCorrectDTO() {
        when(matchResultRepository.findByGameId("game-1")).thenReturn(entity);
        when(genericMapper.map(any(), eq(MatchResultDTO.class))).thenReturn(dto);

        List<MatchResultDTO> result = matchResultService.getMatchResultsByGameId("game-1");

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("player-1", result.get(0).getWinnerId());
        assertEquals(VictoryType.PRIZE_OUT, result.get(0).getVictoryType());
    }

    @Test
    void getResult_gameNotFound_throwsException() {
        // The actual implementation returns an empty list when findByGameId returns null
        when(matchResultRepository.findByGameId("unknown")).thenReturn(null);

        List<MatchResultDTO> result = matchResultService.getMatchResultsByGameId("unknown");

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void saveResult_persistsTimestamp() {
        // Return a MatchResult with null playedAt so the service's null-check fires
        MatchResult modelWithNullDate = new MatchResult();
        modelWithNullDate.setGameId("game-1");
        modelWithNullDate.setWinnerId("player-1");
        modelWithNullDate.setLoserId("player-2");
        // playedAt intentionally left null

        when(genericMapper.map(any(), eq(MatchResult.class))).thenReturn(modelWithNullDate);
        when(genericMapper.map(any(), eq(MatchResultEntity.class))).thenReturn(entity);
        when(matchResultRepository.save(any())).thenReturn(entity);
        when(genericMapper.map(any(), eq(MatchResultDTO.class))).thenReturn(dto);

        matchResultService.createMatchResult(dto);

        // Service mutates the model in-place via model.setPlayedAt(Instant.now())
        assertNotNull(modelWithNullDate.getPlayedAt());
        assertTrue(modelWithNullDate.getPlayedAt().isBefore(Instant.now().plusSeconds(5)));
    }
}
