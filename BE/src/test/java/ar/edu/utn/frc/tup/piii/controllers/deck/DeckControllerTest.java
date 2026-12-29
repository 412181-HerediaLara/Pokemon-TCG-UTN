package ar.edu.utn.frc.tup.piii.controllers.deck;

import ar.edu.utn.frc.tup.piii.dtos.common.DeckDTO;
import ar.edu.utn.frc.tup.piii.services.deck.DeckService;
import ar.edu.utn.frc.tup.piii.utils.auth.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DeckController.class)
@AutoConfigureMockMvc(addFilters = false)
class DeckControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private DeckService deckService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    private static final DeckDTO DECK = DeckDTO.builder()
            .id("deck-1").name("My Deck").userId("user-1").build();

    @Test
    void createDeck_returnsCreated() throws Exception {
        when(deckService.createDeck(any())).thenReturn(DECK);

        mockMvc.perform(post("/api/decks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(DECK)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("deck-1"));
    }

    @Test
    void getDecks_withUserId_returnsOk() throws Exception {
        when(deckService.getDecksByUserId("user-1")).thenReturn(List.of(DECK));

        mockMvc.perform(get("/api/decks").param("userId", "user-1"))
                .andExpect(status().isOk());
    }

    @Test
    void getDecks_noUserId_returnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/decks"))
                .andExpect(status().isOk());
    }

    @Test
    void getDeckById_found_returnsOk() throws Exception {
        when(deckService.getDeckById("deck-1")).thenReturn(DECK);

        mockMvc.perform(get("/api/decks/deck-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("deck-1"));
    }

    @Test
    void getDeckById_notFound_returns404() throws Exception {
        when(deckService.getDeckById("missing")).thenReturn(null);

        mockMvc.perform(get("/api/decks/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateDeck_returnsOk() throws Exception {
        when(deckService.updateDeck(anyString(), any())).thenReturn(DECK);

        mockMvc.perform(put("/api/decks/deck-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(DECK)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("deck-1"));
    }

    @Test
    void deleteDeck_success_returnsNoContent() throws Exception {
        when(deckService.deleteDeck("deck-1")).thenReturn(true);

        mockMvc.perform(delete("/api/decks/deck-1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteDeck_notFound_returns404() throws Exception {
        when(deckService.deleteDeck("missing")).thenReturn(false);

        mockMvc.perform(delete("/api/decks/missing"))
                .andExpect(status().isNotFound());
    }
}
