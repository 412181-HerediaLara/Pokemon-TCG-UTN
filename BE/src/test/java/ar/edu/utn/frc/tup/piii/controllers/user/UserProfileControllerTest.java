package ar.edu.utn.frc.tup.piii.controllers.user;

import ar.edu.utn.frc.tup.piii.domains.entities.MatchResultEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.dtos.common.UpdateProfileRequestDTO;
import ar.edu.utn.frc.tup.piii.repositories.jpa.MatchResultRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.UserRepository;
import ar.edu.utn.frc.tup.piii.services.user.UserService;
import ar.edu.utn.frc.tup.piii.utils.auth.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserProfileController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private MatchResultRepository matchResultRepository;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    private static final UsernamePasswordAuthenticationToken MOCK_AUTH =
            new UsernamePasswordAuthenticationToken("user-1", null, List.of());

    private static UserEntity buildUser(String id, String username) {
        UserEntity u = new UserEntity();
        u.setId(id);
        u.setUsername(username);
        return u;
    }

    @Test
    void getProfile_returnsOk() throws Exception {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(buildUser("user-1", "player1")));
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(List.of());
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(List.of());

        mockMvc.perform(get("/api/users/me/profile").principal(MOCK_AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("player1"))
                .andExpect(jsonPath("$.rank").value("Unranked"));
    }

    @Test
    void getProfile_withWins_returnsMasterRank() throws Exception {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(buildUser("user-1", "champ")));

        MatchResultEntity win = new MatchResultEntity();
        win.setWinnerId("user-1");
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(List.of(win, win, win));
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(List.of());

        mockMvc.perform(get("/api/users/me/profile").principal(MOCK_AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.wins").value(3))
                .andExpect(jsonPath("$.rank").value("Master"));
    }

    @Test
    void getProfile_userNotFound_returns401() throws Exception {
        when(userRepository.findById("user-1")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/users/me/profile").principal(MOCK_AUTH))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateProfile_returnsOk() throws Exception {
        UserEntity updated = buildUser("user-1", "newname");
        when(userService.updateProfile(anyString(), any())).thenReturn(updated);
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(List.of());
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(List.of());

        mockMvc.perform(put("/api/users/me/profile")
                        .principal(MOCK_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateProfileRequestDTO())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("newname"));
    }

    @Test
    void updateProfile_withLosses_returnsBeginnerRank() throws Exception {
        UserEntity updated = buildUser("user-1", "loser");
        when(userService.updateProfile(anyString(), any())).thenReturn(updated);

        MatchResultEntity loss = new MatchResultEntity();
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(List.of());
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(List.of(loss, loss, loss));

        mockMvc.perform(put("/api/users/me/profile")
                        .principal(MOCK_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rank").value("Beginner"));
    }
}
