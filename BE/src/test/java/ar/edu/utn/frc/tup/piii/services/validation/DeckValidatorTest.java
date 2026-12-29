package ar.edu.utn.frc.tup.piii.services.validation;

import ar.edu.utn.frc.tup.piii.domains.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.TrainerEffectType;
import ar.edu.utn.frc.tup.piii.domains.model.Deck;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidDeckException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeckValidatorTest {

    @Mock
    private CardRepository cardRepository;
    @Mock
    private CardService cardService;

    private DeckValidator deckValidator;
    private Deck validDeck;

    @BeforeEach
    void setUp() {
        deckValidator = new DeckValidator(cardRepository, cardService);

        validDeck = new Deck();
        validDeck.setId("deck-1");
        validDeck.setName("Test Deck");
        validDeck.setUserId("user1");
        validDeck.setStaticCardIds(IntStream.range(0, 60)
                .mapToObj(i -> "card-" + i)
                .collect(Collectors.toCollection(ArrayList::new)));
    }

    @Test
    void validate_validDeck_passes() {
        PokemonCardEntity basicPokemon = new PokemonCardEntity();
        basicPokemon.setId("card-0");
        basicPokemon.setStage("BASIC");

        List<CardEntity> allCards = validDeck.getStaticCardIds().stream()
                .map(id -> {
                    PokemonCardEntity c = new PokemonCardEntity();
                    c.setId(id);
                    c.setStage("BASIC");
                    return c;
                })
                .collect(Collectors.toList());

        when(cardRepository.findAllById(validDeck.getStaticCardIds())).thenReturn(allCards);

        assertDoesNotThrow(() -> deckValidator.validate(validDeck));
    }

    @Test
    void validateDeckSize_nullIds_throwsException() {
        validDeck.setStaticCardIds(null);
        assertThrows(InvalidDeckException.class,
                () -> deckValidator.validateDeckSize(validDeck));
    }

    @Test
    void validateDeckSize_tooFewCards_throwsException() {
        validDeck.setStaticCardIds(List.of("card1"));
        assertThrows(InvalidDeckException.class,
                () -> deckValidator.validateDeckSize(validDeck));
    }

    @Test
    void validateDeckSize_tooManyCards_throwsException() {
        validDeck.setStaticCardIds(IntStream.range(0, 70)
                .mapToObj(i -> "card-" + i)
                .collect(Collectors.toList()));
        assertThrows(InvalidDeckException.class,
                () -> deckValidator.validateDeckSize(validDeck));
    }

    @Test
    void validateBasicPokemon_hasBasic_passes() {
        List<CardEntity> cards = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            PokemonCardEntity p = new PokemonCardEntity();
            p.setId("poke-" + i);
            p.setStage(i == 0 ? "BASIC" : "STAGE_1");
            cards.add(p);
        }
        when(cardRepository.findAllById(anyList())).thenReturn(cards);

        assertDoesNotThrow(() -> deckValidator.validateBasicPokemon(validDeck));
    }

    @Test
    void validateBasicPokemon_noBasic_throwsException() {
        List<CardEntity> cards = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            PokemonCardEntity p = new PokemonCardEntity();
            p.setId("poke-" + i);
            p.setStage("STAGE_1");
            cards.add(p);
        }
        when(cardRepository.findAllById(anyList())).thenReturn(cards);

        assertThrows(InvalidDeckException.class,
                () -> deckValidator.validateBasicPokemon(validDeck));
    }

    @Test
    void validateBasicPokemon_noPokemonCards_throwsException() {
        when(cardRepository.findAllById(anyList())).thenReturn(new ArrayList<>());
        assertThrows(InvalidDeckException.class,
                () -> deckValidator.validateBasicPokemon(validDeck));
    }

    @Test
    void validateCardCopies_max4Copies_passes() {
        validDeck.setStaticCardIds(IntStream.range(0, 60)
                .mapToObj(i -> "card-" + (i % 15))
                .collect(Collectors.toList()));
        assertDoesNotThrow(() -> deckValidator.validateCardCopies(validDeck));
    }

    @Test
    void validateCardCopies_exceedsMax_throwsException() {
        List<String> cardIds = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            cardIds.add("same-card");
        }
        for (int i = 0; i < 55; i++) {
            cardIds.add("other-" + i);
        }
        validDeck.setStaticCardIds(cardIds);

        InvalidDeckException ex = assertThrows(InvalidDeckException.class,
                () -> deckValidator.validateCardCopies(validDeck));
        assertTrue(ex.getMessage().contains("same-card"));
    }

    @Test
    void allowsZeroAceSpecCards() {
        List<CardEntity> mockCards = createMockCards();
        when(cardRepository.findAllById(validDeck.getStaticCardIds())).thenReturn(mockCards);
        assertDoesNotThrow(() -> deckValidator.validateAceSpec(validDeck));
    }

    @Test
    void allowsOneAceSpecByEffectType() {
        List<CardEntity> mockCards = createMockCards();
        TrainerCardEntity aceSpec = new TrainerCardEntity();
        aceSpec.setEffectType(TrainerEffectType.ACE_SPEC);
        mockCards.set(1, aceSpec);
        when(cardRepository.findAllById(validDeck.getStaticCardIds())).thenReturn(mockCards);

        assertDoesNotThrow(() -> deckValidator.validateAceSpec(validDeck));
    }

    @Test
    void allowsOneAceSpecByText() {
        List<CardEntity> mockCards = createMockCards();
        TrainerCardEntity aceSpec = new TrainerCardEntity();
        aceSpec.setText("You can't have more than 1 ACE SPEC card in your deck.");
        mockCards.set(1, aceSpec);
        when(cardRepository.findAllById(validDeck.getStaticCardIds())).thenReturn(mockCards);

        assertDoesNotThrow(() -> deckValidator.validateAceSpec(validDeck));
    }

    @Test
    void rejectsTwoAceSpecByEffectType() {
        List<CardEntity> mockCards = createMockCards();
        TrainerCardEntity ace1 = new TrainerCardEntity();
        ace1.setEffectType(TrainerEffectType.ACE_SPEC);
        mockCards.set(1, ace1);

        TrainerCardEntity ace2 = new TrainerCardEntity();
        ace2.setEffectType(TrainerEffectType.ACE_SPEC);
        mockCards.set(2, ace2);
        when(cardRepository.findAllById(validDeck.getStaticCardIds())).thenReturn(mockCards);

        InvalidDeckException ex = assertThrows(InvalidDeckException.class,
                () -> deckValidator.validateAceSpec(validDeck));
        assertTrue(ex.getMessage().contains("ACE SPEC"));
        assertTrue(ex.getMessage().contains("Found: 2"));
    }

    @Test
    void rejectsTwoAceSpecByText() {
        List<CardEntity> mockCards = createMockCards();
        TrainerCardEntity ace1 = new TrainerCardEntity();
        ace1.setText("ACE SPEC: You can't have more than 1.");
        mockCards.set(1, ace1);

        TrainerCardEntity ace2 = new TrainerCardEntity();
        ace2.setText("This is an ACE SPEC card.");
        mockCards.set(2, ace2);
        when(cardRepository.findAllById(validDeck.getStaticCardIds())).thenReturn(mockCards);

        InvalidDeckException ex = assertThrows(InvalidDeckException.class,
                () -> deckValidator.validateAceSpec(validDeck));
        assertTrue(ex.getMessage().contains("ACE SPEC"));
    }

    @Test
    void rejectsMixedAceSpecDetection() {
        List<CardEntity> mockCards = createMockCards();
        TrainerCardEntity byType = new TrainerCardEntity();
        byType.setEffectType(TrainerEffectType.ACE_SPEC);
        mockCards.set(1, byType);

        TrainerCardEntity byText = new TrainerCardEntity();
        byText.setText("Contains ACE SPEC in text");
        mockCards.set(2, byText);
        when(cardRepository.findAllById(validDeck.getStaticCardIds())).thenReturn(mockCards);

        InvalidDeckException ex = assertThrows(InvalidDeckException.class,
                () -> deckValidator.validateAceSpec(validDeck));
        assertTrue(ex.getMessage().contains("Found: 2"));
    }

    @Test
    void allowsMoreThanFourBasicEnergyCopies() {
        List<String> cardIds = new ArrayList<>(validDeck.getStaticCardIds());
        for (int i = 0; i < 5; i++) {
            cardIds.set(i, "fire-energy");
        }
        validDeck.setStaticCardIds(cardIds);
        lenient().when(cardService.isBasicEnergy("fire-energy")).thenReturn(true);

        assertDoesNotThrow(() -> deckValidator.validateCardCopies(validDeck));
    }

    @Test
    void rejectsMoreThanFourSpecialEnergyCopies() {
        List<String> cardIds = new ArrayList<>(validDeck.getStaticCardIds());
        for (int i = 0; i < 5; i++) {
            cardIds.set(i, "double-colorless");
        }
        validDeck.setStaticCardIds(cardIds);
        lenient().when(cardService.isBasicEnergy("double-colorless")).thenReturn(false);

        InvalidDeckException ex = assertThrows(InvalidDeckException.class,
                () -> deckValidator.validateCardCopies(validDeck));
        assertTrue(ex.getMessage().contains("double-colorless"));
    }

    @Test
    void allowsFourSpecialEnergyCopies() {
        List<String> cardIds = new ArrayList<>(validDeck.getStaticCardIds());
        for (int i = 0; i < 4; i++) {
            cardIds.set(i, "rainbow-energy");
        }
        validDeck.setStaticCardIds(cardIds);
        lenient().when(cardService.isBasicEnergy("rainbow-energy")).thenReturn(false);

        assertDoesNotThrow(() -> deckValidator.validateCardCopies(validDeck));
    }

    @Test
    void allowsMoreThanFourCopiesWhenMixedWithBasicEnergy() {
        List<String> cardIds = new ArrayList<>(validDeck.getStaticCardIds());
        for (int i = 0; i < 59; i++) {
            cardIds.set(i, "fire-energy");
        }
        validDeck.setStaticCardIds(cardIds);
        lenient().when(cardService.isBasicEnergy("fire-energy")).thenReturn(true);

        assertDoesNotThrow(() -> deckValidator.validateCardCopies(validDeck));
    }

    private List<CardEntity> createMockCards() {
        List<CardEntity> cards = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            PokemonCardEntity c = new PokemonCardEntity();
            c.setId("card-" + i);
            c.setStage("BASIC");
            cards.add(c);
        }
        return cards;
    }
}
