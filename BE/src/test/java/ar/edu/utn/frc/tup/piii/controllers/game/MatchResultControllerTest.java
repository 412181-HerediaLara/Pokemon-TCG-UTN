package ar.edu.utn.frc.tup.piii.controllers.game;

import ar.edu.utn.frc.tup.piii.domains.entities.MatchResultEntity;
import ar.edu.utn.frc.tup.piii.repositories.jpa.MatchResultRepository;
import ar.edu.utn.frc.tup.piii.utils.auth.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MatchResultController.class)
@AutoConfigureMockMvc(addFilters = false)
class MatchResultControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MatchResultRepository matchResultRepository;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    private static MatchResultEntity buildResult(Long id, String winnerId, String loserId) {
        MatchResultEntity r = new MatchResultEntity();
        r.setId(id);
        r.setGameId("game-1");
        r.setWinnerId(winnerId);
        r.setLoserId(loserId);
        r.setPlayedAt(Instant.now());
        r.setDurationSeconds(120L);
        return r;
    }

    @Test
    void getAll_returnsOk() throws Exception {
        when(matchResultRepository.findAll()).thenReturn(List.of(buildResult(1L, "user-1", "user-2")));

        mockMvc.perform(get("/api/match-results"))
                .andExpect(status().isOk());
    }

    @Test
    void getById_found_returnsOk() throws Exception {
        when(matchResultRepository.findById(1L)).thenReturn(Optional.of(buildResult(1L, "user-1", "user-2")));

        mockMvc.perform(get("/api/match-results/1"))
                .andExpect(status().isOk());
    }

    @Test
    void getById_notFound_returns404() throws Exception {
        when(matchResultRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/match-results/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getByWinnerId_returnsOk() throws Exception {
        when(matchResultRepository.findByWinnerId("user-1"))
                .thenReturn(List.of(buildResult(1L, "user-1", "user-2")));

        mockMvc.perform(get("/api/match-results/winner/user-1"))
                .andExpect(status().isOk());
    }

    @Test
    void getByLoserId_returnsOk() throws Exception {
        when(matchResultRepository.findByLoserId("user-2"))
                .thenReturn(List.of(buildResult(1L, "user-1", "user-2")));

        mockMvc.perform(get("/api/match-results/loser/user-2"))
                .andExpect(status().isOk());
    }

    @Test
    void getByPlayerId_returnsOk() throws Exception {
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(List.of(buildResult(1L, "user-1", "user-2")));
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(List.of());

        mockMvc.perform(get("/api/match-results/by-player/user-1"))
                .andExpect(status().isOk());
    }

    @Test
    void create_returnsOk() throws Exception {
        MatchResultEntity result = buildResult(1L, "user-1", "user-2");
        when(matchResultRepository.save(any())).thenReturn(result);

        mockMvc.perform(post("/api/match-results")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(result)))
                .andExpect(status().isOk());
    }

    @Test
    void delete_exists_returnsNoContent() throws Exception {
        when(matchResultRepository.existsById(1L)).thenReturn(true);

        mockMvc.perform(delete("/api/match-results/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_notFound_returns404() throws Exception {
        when(matchResultRepository.existsById(99L)).thenReturn(false);

        mockMvc.perform(delete("/api/match-results/99"))
                .andExpect(status().isNotFound());
    }
}
