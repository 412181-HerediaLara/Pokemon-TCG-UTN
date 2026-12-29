package ar.edu.utn.frc.tup.piii.controllers.user;

import ar.edu.utn.frc.tup.piii.exceptions.GameException;
import ar.edu.utn.frc.tup.piii.services.user.FriendshipService;
import ar.edu.utn.frc.tup.piii.services.user.OnlineStatusService;
import ar.edu.utn.frc.tup.piii.utils.auth.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FriendController.class)
@AutoConfigureMockMvc(addFilters = false)
class FriendControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FriendshipService friendshipService;

    @MockitoBean
    private OnlineStatusService onlineStatusService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    private static final UsernamePasswordAuthenticationToken MOCK_AUTH =
            new UsernamePasswordAuthenticationToken("user-1", null, List.of());

    @Test
    void getFriends_returnsOk() throws Exception {
        when(friendshipService.getFriends("user-1")).thenReturn(List.of());

        mockMvc.perform(get("/api/friends").principal(MOCK_AUTH))
                .andExpect(status().isOk());
    }

    @Test
    void getIncomingRequests_returnsOk() throws Exception {
        when(friendshipService.getIncomingRequests("user-1")).thenReturn(List.of());

        mockMvc.perform(get("/api/friends/requests").principal(MOCK_AUTH))
                .andExpect(status().isOk());
    }

    @Test
    void sendRequest_valid_returnsOk() throws Exception {
        doNothing().when(friendshipService).sendRequest(anyString(), anyString());

        mockMvc.perform(post("/api/friends/request")
                        .principal(MOCK_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"user-2\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void sendRequest_blankUsername_returns400() throws Exception {
        mockMvc.perform(post("/api/friends/request")
                        .principal(MOCK_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sendRequest_gameException_returns400() throws Exception {
        doThrow(new GameException("Already friends"))
                .when(friendshipService).sendRequest(anyString(), anyString());

        mockMvc.perform(post("/api/friends/request")
                        .principal(MOCK_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"user-2\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void acceptRequest_returnsOk() throws Exception {
        doNothing().when(friendshipService).acceptRequest(anyString(), anyString());

        mockMvc.perform(post("/api/friends/req-1/accept").principal(MOCK_AUTH))
                .andExpect(status().isOk());
    }

    @Test
    void acceptRequest_gameException_returns400() throws Exception {
        doThrow(new GameException("Not found"))
                .when(friendshipService).acceptRequest(anyString(), anyString());

        mockMvc.perform(post("/api/friends/req-1/accept").principal(MOCK_AUTH))
                .andExpect(status().isBadRequest());
    }

    @Test
    void declineRequest_returnsOk() throws Exception {
        doNothing().when(friendshipService).declineRequest(anyString(), anyString());

        mockMvc.perform(post("/api/friends/req-1/decline").principal(MOCK_AUTH))
                .andExpect(status().isOk());
    }

    @Test
    void declineRequest_gameException_returns400() throws Exception {
        doThrow(new GameException("Error"))
                .when(friendshipService).declineRequest(anyString(), anyString());

        mockMvc.perform(post("/api/friends/req-1/decline").principal(MOCK_AUTH))
                .andExpect(status().isBadRequest());
    }

    @Test
    void removeFriend_returnsOk() throws Exception {
        doNothing().when(friendshipService).removeFriend(anyString(), anyString());

        mockMvc.perform(delete("/api/friends/friendship-1").principal(MOCK_AUTH))
                .andExpect(status().isOk());
    }

    @Test
    void removeFriend_gameException_returns400() throws Exception {
        doThrow(new GameException("Not found"))
                .when(friendshipService).removeFriend(anyString(), anyString());

        mockMvc.perform(delete("/api/friends/friendship-1").principal(MOCK_AUTH))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getPublicProfile_returnsOk() throws Exception {
        when(friendshipService.getPublicProfile("user-2")).thenReturn(Map.of("username", "player2"));

        mockMvc.perform(get("/api/friends/users/user-2/public-profile").principal(MOCK_AUTH))
                .andExpect(status().isOk());
    }

    @Test
    void getPublicProfile_gameException_returns400() throws Exception {
        doThrow(new GameException("Not found")).when(friendshipService).getPublicProfile(anyString());

        mockMvc.perform(get("/api/friends/users/missing/public-profile").principal(MOCK_AUTH))
                .andExpect(status().isBadRequest());
    }
}
