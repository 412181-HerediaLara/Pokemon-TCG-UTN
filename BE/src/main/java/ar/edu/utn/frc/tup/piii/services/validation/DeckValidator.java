package ar.edu.utn.frc.tup.piii.services.validation;

import ar.edu.utn.frc.tup.piii.domains.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.TrainerEffectType;
import ar.edu.utn.frc.tup.piii.domains.model.Deck;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidDeckException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * SPEC-RULES-001, SPEC-RULES-002, SPEC-RULES-003
 * Validation service for deck constraints
 * Methods: validate(), validateDeckSize(), validateCardCopies(), validateBasicPokemon()
 * Implements GAME_SPEC.md REGLA-01
 */
@Component
public class DeckValidator {

    private static final int DECK_SIZE = 60;
    private static final int MAX_COPIES = 4;

    private final CardRepository cardRepository;
    private final CardService cardService;

    public DeckValidator(CardRepository cardRepository, CardService cardService) {
        this.cardRepository = cardRepository;
        this.cardService = cardService;
    }

    public void validate(Deck deck) {
        validateDeckSize(deck);
        validateBasicPokemon(deck);
        validateCardCopies(deck);
        validateAceSpec(deck);
    }

    void validateDeckSize(Deck deck) {
        if (deck.getStaticCardIds() == null || deck.getStaticCardIds().size() != DECK_SIZE) {
            throw new InvalidDeckException("Deck must contain exactly " + DECK_SIZE + " cards");
        }
    }

    void validateBasicPokemon(Deck deck) {
        List<CardEntity> cards = cardRepository.findAllById(deck.getStaticCardIds());
        boolean hasBasic = cards.stream()
                .filter(c -> c instanceof PokemonCardEntity)
                .map(c -> (PokemonCardEntity) c)
                .anyMatch(p -> "BASIC".equalsIgnoreCase(p.getStage()));

        if (!hasBasic) {
            throw new InvalidDeckException("Deck must contain at least 1 Basic Pokemon card");
        }
    }

    void validateAceSpec(Deck deck) {
        List<CardEntity> cards = cardRepository.findAllById(deck.getStaticCardIds());
        long count = cards.stream().filter(this::isAceSpec).count();
        if (count > 1) {
            throw new InvalidDeckException(
                    "Deck can contain at most 1 ACE SPEC card. Found: " + count);
        }
    }

    private boolean isAceSpec(CardEntity card) {
        if (card instanceof TrainerCardEntity trainer) {
            if (trainer.getEffectType() == TrainerEffectType.ACE_SPEC) {
                return true;
            }
            if (trainer.getText() != null
                    && trainer.getText().toUpperCase().contains("ACE SPEC")) {
                return true;
            }
        }
        return false;
    }

    void validateCardCopies(Deck deck) {
        Map<String, Long> cardCounts = deck.getStaticCardIds().stream()
                .collect(Collectors.groupingBy(id -> id, Collectors.counting()));

        for (Map.Entry<String, Long> entry : cardCounts.entrySet()) {
            String cardId = entry.getKey();
            if (cardService.isBasicEnergy(cardId)) {
                continue;
            }
            if (entry.getValue() > MAX_COPIES) {
                throw new InvalidDeckException(
                        "Card " + cardId + " appears " + entry.getValue()
                                + " times (max " + MAX_COPIES + " copies allowed)");
            }
        }
    }
}
