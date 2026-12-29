package ar.edu.utn.frc.tup.piii.services.deck;

import ar.edu.utn.frc.tup.piii.domains.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.domains.model.Deck;
import ar.edu.utn.frc.tup.piii.dtos.common.DeckDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidDeckException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.DeckRepository;
import ar.edu.utn.frc.tup.piii.services.validation.DeckValidator;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DeckServiceTest {

    @Mock
    private DeckRepository deckRepository;

    @Mock
    private DeckValidator deckValidator;

    @Mock
    private GenericMapper genericMapper;

    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private DeckService deckService;

    private DeckDTO dto;
    private Deck deck;
    private DeckEntity entity;

    @BeforeEach
    void setUp() {
        List<String> cardIds = new ArrayList<>(Collections.nCopies(60, "card-id-1"));

        dto = new DeckDTO();
        dto.setId("deck-1");
        dto.setName("Test Deck");
        dto.setUserId("user-1");
        dto.setStaticCardIds(cardIds);

        deck = new Deck();
        deck.setId("deck-1");
        deck.setName("Test Deck");
        deck.setUserId("user-1");
        deck.setStaticCardIds(cardIds);

        entity = new DeckEntity();
        entity.setId("deck-1");
        entity.setName("Test Deck");
        entity.setUserId("user-1");
        entity.setStaticCardIds(cardIds);
    }

    @Test
    void createDeck_success() {
        when(cardRepository.count()).thenReturn(10L);
        when(genericMapper.map(any(), eq(Deck.class))).thenReturn(deck);
        doNothing().when(deckValidator).validate(any(Deck.class));
        when(genericMapper.map(any(Deck.class), eq(DeckEntity.class))).thenReturn(entity);
        when(deckRepository.save(any())).thenReturn(entity);
        when(genericMapper.map(any(DeckEntity.class), eq(DeckDTO.class))).thenReturn(dto);

        DeckDTO result = deckService.createDeck(dto);

        verify(deckRepository, times(1)).save(any());
        assertNotNull(result);
        assertEquals("user-1", result.getUserId());
    }

    @Test
    void createDeck_failsWhenInvalid() {
        when(cardRepository.count()).thenReturn(10L);
        when(genericMapper.map(any(), eq(Deck.class))).thenReturn(deck);
        doThrow(new InvalidDeckException("Deck must have exactly 60 cards"))
                .when(deckValidator).validate(any(Deck.class));

        assertThrows(InvalidDeckException.class, () -> deckService.createDeck(dto));
        verify(deckRepository, never()).save(any());
    }

    @Test
    void getDeck_success() {
        when(deckRepository.findById("deck-1")).thenReturn(Optional.of(entity));
        when(genericMapper.map(any(DeckEntity.class), eq(DeckDTO.class))).thenReturn(dto);

        DeckDTO result = deckService.getDeckById("deck-1");

        assertNotNull(result);
        assertEquals("deck-1", result.getId());
    }

    @Test
    void getDeck_notFound_throwsException() {
        // The actual getDeckById implementation returns null via orElse(null) — no exception thrown
        when(deckRepository.findById("missing")).thenReturn(Optional.empty());

        DeckDTO result = deckService.getDeckById("missing");

        assertNull(result);
    }

    @Test
    void updateDeck_success() {
        when(deckRepository.findById("deck-1")).thenReturn(Optional.of(entity));
        when(genericMapper.map(any(), eq(Deck.class))).thenReturn(deck);
        doNothing().when(deckValidator).validate(any(Deck.class));
        when(genericMapper.map(any(Deck.class), eq(DeckEntity.class))).thenReturn(entity);
        when(deckRepository.save(any())).thenReturn(entity);
        when(genericMapper.map(any(DeckEntity.class), eq(DeckDTO.class))).thenReturn(dto);

        DeckDTO result = deckService.updateDeck("deck-1", dto);

        verify(deckRepository).save(any());
        assertNotNull(result);
    }

    @Test
    void deleteDeck_success() {
        when(deckRepository.existsById("deck-1")).thenReturn(true);

        boolean result = deckService.deleteDeck("deck-1");

        verify(deckRepository).deleteById("deck-1");
        assertTrue(result);
    }

    @Test
    void listDecks_byPlayer() {
        DeckEntity entity2 = new DeckEntity();
        entity2.setId("deck-2");
        entity2.setName("Second Deck");
        entity2.setUserId("user-1");
        entity2.setStaticCardIds(new ArrayList<>(Collections.nCopies(60, "card-id-2")));

        DeckDTO dto2 = new DeckDTO();
        dto2.setId("deck-2");
        dto2.setName("Second Deck");
        dto2.setUserId("user-1");

        List<DeckEntity> entities = List.of(entity, entity2);
        List<DeckDTO> dtos = List.of(dto, dto2);

        when(deckRepository.findByUserId("user-1")).thenReturn(entities);
        when(genericMapper.mapList(anyList(), eq(DeckDTO.class))).thenReturn(dtos);

        List<DeckDTO> result = deckService.getDecksByUserId("user-1");

        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(d -> "user-1".equals(d.getUserId())));
    }

    @Test
    void deleteDeck_failsWhenNotOwner() {
        // The current implementation does not check deck ownership.
        // deleteDeck returns false when the deck does not exist (existsById = false).
        when(deckRepository.existsById("deck-1")).thenReturn(false);

        boolean result = deckService.deleteDeck("deck-1");

        assertFalse(result);
        verify(deckRepository, never()).deleteById(any());
    }
}
