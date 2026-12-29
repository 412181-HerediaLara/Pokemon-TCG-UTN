package ar.edu.utn.frc.tup.piii.controllers.card;

import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import ar.edu.utn.frc.tup.piii.utils.auth.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CardController.class)
@AutoConfigureMockMvc(addFilters = false)
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CardService cardService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    void getAll_nonEmpty_returnsOk() throws Exception {
        when(cardService.getAll()).thenReturn(List.of(CardDTO.builder().id("c1").build()));

        mockMvc.perform(get("/api/cards"))
                .andExpect(status().isOk());
    }

    @Test
    void getAll_empty_returns404() throws Exception {
        when(cardService.getAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/cards"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getCardById_found_returnsOk() throws Exception {
        when(cardService.getCardById("c1")).thenReturn(Optional.of(CardDTO.builder().id("c1").build()));

        mockMvc.perform(get("/api/cards/c1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("c1"));
    }

    @Test
    void getCardById_notFound_returns404() throws Exception {
        when(cardService.getCardById("missing")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/cards/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchCards_found_returnsOk() throws Exception {
        when(cardService.searchCards(any(), any(), any(), any()))
                .thenReturn(List.of(CardDTO.builder().id("c1").build()));

        mockMvc.perform(get("/api/cards/search").param("name", "Charizard"))
                .andExpect(status().isOk());
    }

    @Test
    void searchCards_empty_returns404() throws Exception {
        when(cardService.searchCards(any(), any(), any(), any())).thenReturn(List.of());

        mockMvc.perform(get("/api/cards/search").param("name", "ZZZ"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createCard_saved_returnsOk() throws Exception {
        when(cardService.saveCard(any())).thenReturn(true);

        mockMvc.perform(post("/api/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"c1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void createCard_failed_returns400() throws Exception {
        when(cardService.saveCard(any())).thenReturn(false);

        mockMvc.perform(post("/api/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"c1\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getPaginated_withParams_returnsOk() throws Exception {
        when(cardService.getCardPaginated(any())).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/cards/paginated").param("page", "0").param("size", "10"))
                .andExpect(status().isOk());
    }

    @Test
    void getPaginated_noParams_returnsOk() throws Exception {
        when(cardService.getAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/cards/paginated"))
                .andExpect(status().isOk());
    }

    @Test
    void getCardsBySuperType_returnsOk() throws Exception {
        when(cardService.getCardBySuperType(anyString(), any())).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/cards/type/Pokemon"))
                .andExpect(status().isOk());
    }
}
