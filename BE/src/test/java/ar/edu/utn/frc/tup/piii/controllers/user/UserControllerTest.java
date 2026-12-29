package ar.edu.utn.frc.tup.piii.controllers.user;

import ar.edu.utn.frc.tup.piii.domains.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.dtos.common.UserDTO;
import ar.edu.utn.frc.tup.piii.services.user.OnlineStatusService;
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
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private OnlineStatusService onlineStatusService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    private static final UsernamePasswordAuthenticationToken USER_AUTH =
            new UsernamePasswordAuthenticationToken("user-1", null, List.of());

    private static final UsernamePasswordAuthenticationToken ADMIN_AUTH =
            new UsernamePasswordAuthenticationToken("admin", null,
                    List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

    private static UserEntity buildEntity(String id, String username) {
        UserEntity e = new UserEntity();
        e.setId(id);
        e.setUsername(username);
        return e;
    }

    @Test
    void heartbeat_returnsOk() throws Exception {
        doNothing().when(onlineStatusService).markOnline("user-1");

        mockMvc.perform(post("/api/users/heartbeat").principal(USER_AUTH))
                .andExpect(status().isOk());
    }

    @Test
    void createUser_returnsCreated() throws Exception {
        when(userService.createUser(any())).thenReturn(buildEntity("user-new", "newuser"));

        UserDTO dto = UserDTO.builder().username("newuser").build();
        mockMvc.perform(post("/api/users")
                        .principal(ADMIN_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated());
    }

    @Test
    void updateUser_found_returnsOk() throws Exception {
        when(userService.findById("user-1")).thenReturn(Optional.of(buildEntity("user-1", "user1")));
        when(userService.updateUser(anyString(), any())).thenReturn(buildEntity("user-1", "updated"));

        UserDTO dto = UserDTO.builder().username("updated").build();
        mockMvc.perform(put("/api/users/user-1")
                        .principal(ADMIN_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());
    }

    @Test
    void updateUser_notFound_returns404() throws Exception {
        when(userService.findById("missing")).thenReturn(Optional.empty());

        UserDTO dto = UserDTO.builder().username("x").build();
        mockMvc.perform(put("/api/users/missing")
                        .principal(ADMIN_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteUser_found_returnsNoContent() throws Exception {
        when(userService.findById("user-1")).thenReturn(Optional.of(buildEntity("user-1", "user1")));
        doNothing().when(userService).deleteUser("user-1");

        mockMvc.perform(delete("/api/users/user-1").principal(ADMIN_AUTH))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteUser_notFound_returns404() throws Exception {
        when(userService.findById("missing")).thenReturn(Optional.empty());

        mockMvc.perform(delete("/api/users/missing").principal(ADMIN_AUTH))
                .andExpect(status().isNotFound());
    }
}
