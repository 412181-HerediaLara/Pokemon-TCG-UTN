package ar.edu.utn.frc.tup.piii.controllers.game;

import ar.edu.utn.frc.tup.piii.dtos.common.GameLogDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameLogService;
import ar.edu.utn.frc.tup.piii.utils.auth.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GameLogController.class)
@AutoConfigureMockMvc(addFilters = false)
class GameLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GameLogService gameLogService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    private static final GameLogDTO LOG = GameLogDTO.builder()
            .id(1L).gameId("game-1").playerId("user-1").actionType("ATTACK").build();

    @Test
    void getLogs_byGameId_returnsOk() throws Exception {
        when(gameLogService.getLogsByGameId("game-1")).thenReturn(List.of(LOG));

        mockMvc.perform(get("/api/game-logs").param("gameId", "game-1"))
                .andExpect(status().isOk());
    }

    @Test
    void getLogs_byPlayerId_returnsOk() throws Exception {
        when(gameLogService.getLogsByPlayerId("user-1")).thenReturn(List.of(LOG));

        mockMvc.perform(get("/api/game-logs").param("playerId", "user-1"))
                .andExpect(status().isOk());
    }

    @Test
    void getLogs_noParams_returnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/game-logs"))
                .andExpect(status().isOk());
    }

    @Test
    void getLogById_found_returnsOk() throws Exception {
        when(gameLogService.getLogById(1L)).thenReturn(LOG);

        mockMvc.perform(get("/api/game-logs/1"))
                .andExpect(status().isOk());
    }

    @Test
    void getLogById_notFound_returns404() throws Exception {
        when(gameLogService.getLogById(99L)).thenReturn(null);

        mockMvc.perform(get("/api/game-logs/99"))
                .andExpect(status().isNotFound());
    }
}
