package ar.edu.utn.frc.tup.piii.controllers.game;

import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.UserRepository;
import ar.edu.utn.frc.tup.piii.services.game.AttackService;
import ar.edu.utn.frc.tup.piii.services.game.GameService;
import ar.edu.utn.frc.tup.piii.services.game.MainActionService;
import ar.edu.utn.frc.tup.piii.services.game.PokemonSwitchService;
import ar.edu.utn.frc.tup.piii.services.game.TurnService;
import ar.edu.utn.frc.tup.piii.utils.auth.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GameController.class)
@AutoConfigureMockMvc(addFilters = false)
class GameControllerTest {

    @Autowired
    private MockMvc mockMvc;


    @MockitoBean
    private GameService gameService;

    @MockitoBean
    private MainActionService mainActionService;

    @MockitoBean
    private PokemonSwitchService pokemonSwitchService;

    @MockitoBean
    private GameJpaRepository gameRepository;

    @MockitoBean
    private TurnService turnService;

    @MockitoBean
    private AttackService attackService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    private static final GameStateDTO GAME_DTO = GameStateDTO.builder()
            .gameId("game-1").build();

    private static final GameStateEntity GAME_ENTITY = new GameStateEntity();

    @Test
    void createGame_returnsCreated() throws Exception {
        when(gameService.createGame("user-1", "deck-1")).thenReturn(GAME_DTO);

        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-1\",\"deckId\":\"deck-1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameId").value("game-1"));
    }

    @Test
    void createGame_missingUserId_returns400() throws Exception {
        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deckId\":\"deck-1\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void joinGame_returnsOk() throws Exception {
        when(gameService.joinGame("game-1", "user-2", "deck-2")).thenReturn(GAME_DTO);

        mockMvc.perform(post("/api/games/game-1/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-2\",\"deckId\":\"deck-2\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void getGame_found_returnsOk() throws Exception {
        when(gameService.getGameState("game-1")).thenReturn(GAME_DTO);

        mockMvc.perform(get("/api/games/game-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value("game-1"));
    }

    @Test
    void getGame_notFound_returns404() throws Exception {
        when(gameService.getGameState("missing")).thenThrow(new GameNotFoundException("not found"));

        mockMvc.perform(get("/api/games/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    void startGame_returnsOk() throws Exception {
        when(gameService.getGameEntityById("game-1")).thenReturn(GAME_ENTITY);
        when(turnService.startFirstTurn(any())).thenReturn(GAME_DTO);

        mockMvc.perform(post("/api/games/game-1/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void drawCard_returnsOk() throws Exception {
        when(gameService.getGameEntityById("game-1")).thenReturn(GAME_ENTITY);
        when(turnService.executeDrawCard(any(), anyString())).thenReturn(GAME_DTO);

        mockMvc.perform(post("/api/games/game-1/moves/draw")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void playCard_playBasic_returnsOk() throws Exception {
        when(gameService.getGameEntityById("game-1")).thenReturn(GAME_ENTITY);
        when(mainActionService.playBasicPokemon(any(), anyString(), anyString(), any()))
                .thenReturn(GAME_DTO);

        mockMvc.perform(post("/api/games/game-1/moves/play")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-1\",\"actionType\":\"PLAY_BASIC\",\"cardId\":\"c1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void playCard_attachEnergy_returnsOk() throws Exception {
        when(gameService.getGameEntityById("game-1")).thenReturn(GAME_ENTITY);
        when(mainActionService.attachEnergy(any(), anyString(), anyString(), any()))
                .thenReturn(GAME_DTO);

        mockMvc.perform(post("/api/games/game-1/moves/play")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-1\",\"actionType\":\"ATTACH_ENERGY\",\"cardId\":\"e1\",\"targetInstanceId\":\"inst-1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void attack_returnsOk() throws Exception {
        when(gameService.getGameEntityById("game-1")).thenReturn(GAME_ENTITY);
        when(attackService.executeAttack(any(), anyString(), anyInt())).thenReturn(GAME_DTO);

        mockMvc.perform(post("/api/games/game-1/moves/attack")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-1\",\"attackIndex\":0}"))
                .andExpect(status().isOk());
    }

    @Test
    void attack_invalidMove_returns400() throws Exception {
        when(gameService.getGameEntityById("game-1")).thenReturn(GAME_ENTITY);
        when(attackService.executeAttack(any(), anyString(), anyInt()))
                .thenThrow(new InvalidMoveException("Cannot attack"));

        mockMvc.perform(post("/api/games/game-1/moves/attack")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-1\",\"attackIndex\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void switchPokemon_returnsOk() throws Exception {
        when(gameService.getGameEntityById("game-1")).thenReturn(GAME_ENTITY);
        when(pokemonSwitchService.retreat(any(), anyString(), any())).thenReturn(GAME_DTO);

        mockMvc.perform(post("/api/games/game-1/moves/switch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-1\",\"benchTargetInstanceId\":\"bench-1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void concede_returnsOk() throws Exception {
        MatchResultDTO result = MatchResultDTO.builder().gameId("game-1").winnerId("user-2").build();
        when(gameService.concede("game-1", "user-1")).thenReturn(result);

        mockMvc.perform(post("/api/games/game-1/concede")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void getHistory_returnsOk() throws Exception {
        MatchResultDTO result = MatchResultDTO.builder().gameId("game-1").build();
        when(gameService.getHistory("game-1")).thenReturn(result);

        mockMvc.perform(get("/api/games/game-1/history"))
                .andExpect(status().isOk());
    }

    @Test
    void getLobbyRooms_returnsOk() throws Exception {
        GameStateEntity g = new GameStateEntity();
        g.setGameId("game-1");
        g.setPhase(GamePhase.AWAITING_PLAYERS);
        when(gameRepository.findByPhaseIn(any())).thenReturn(List.of(g));
        when(userRepository.findById(any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/games/lobby"))
                .andExpect(status().isOk());
    }

    @Test
    void leaveGame_returnsOk() throws Exception {
        when(gameService.leaveGame("game-1", "user-1")).thenReturn(GAME_DTO);

        mockMvc.perform(post("/api/games/game-1/leave")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void setDeck_returnsOk() throws Exception {
        when(gameService.setDeck("game-1", "user-1", "deck-1")).thenReturn(GAME_DTO);

        mockMvc.perform(post("/api/games/game-1/set-deck")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-1\",\"deckId\":\"deck-1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void cancelGame_returnsOk() throws Exception {
        when(gameService.cancelGame("game-1", "user-1")).thenReturn(GAME_DTO);

        mockMvc.perform(delete("/api/games/game-1").param("userId", "user-1"))
                .andExpect(status().isOk());
    }
}
