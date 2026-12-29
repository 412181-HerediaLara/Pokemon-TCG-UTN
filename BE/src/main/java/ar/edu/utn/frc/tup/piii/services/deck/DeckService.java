package ar.edu.utn.frc.tup.piii.services.deck;

import ar.edu.utn.frc.tup.piii.domains.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.domains.model.Deck;
import ar.edu.utn.frc.tup.piii.dtos.common.DeckDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidDeckException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.DeckRepository;
import ar.edu.utn.frc.tup.piii.services.validation.DeckValidator;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * SPEC-DECK-001, SPEC-DECK-002, SPEC-DECK-003, SPEC-DECK-004
 * Service for deck management
 * Methods: createDeck(), getDecksByUserId(), updateDeck(), deleteDeck()
 * Validates deck constraints via DeckValidator
 */
@Service
public class DeckService {

    private final DeckRepository deckRepository;
    private final DeckValidator deckValidator;
    private final GenericMapper genericMapper;
    private final CardRepository cardRepository;

    public DeckService(DeckRepository deckRepository, DeckValidator deckValidator,
                       GenericMapper genericMapper, CardRepository cardRepository) {
        this.deckRepository = deckRepository;
        this.deckValidator = deckValidator;
        this.genericMapper = genericMapper;
        this.cardRepository = cardRepository;
    }

    @Transactional
    public DeckDTO createDeck(DeckDTO dto) {
        if (cardRepository.count() == 0) {
            throw new IllegalStateException("Card catalog not synced yet. Deck creation is not available. Please wait for the sync to complete.");
        }

        Deck deck = genericMapper.map(dto, Deck.class);
        deck.setId(UUID.randomUUID().toString());

        deckValidator.validate(deck);

        DeckEntity entity = genericMapper.map(deck, DeckEntity.class);
        DeckEntity saved = deckRepository.save(entity);
        return genericMapper.map(saved, DeckDTO.class);
    }

    @Transactional(readOnly = true)
    public List<DeckDTO> getDecksByUserId(String userId) {
        return genericMapper.mapList(deckRepository.findByUserId(userId), DeckDTO.class);
    }

    @Transactional(readOnly = true)
    public DeckDTO getDeckById(String id) {
        return deckRepository.findById(id)
                .map(e -> genericMapper.map(e, DeckDTO.class))
                .orElse(null);
    }

    @Transactional
    public DeckDTO updateDeck(String id, DeckDTO dto) {
        DeckEntity existing = deckRepository.findById(id)
                .orElseThrow(() -> new InvalidDeckException("Deck not found: " + id));

        Deck deck = genericMapper.map(dto, Deck.class);
        deck.setId(id);
        if (dto.getName() == null) {
            deck.setName(existing.getName());
        }
        if (dto.getUserId() == null) {
            deck.setUserId(existing.getUserId());
        }
        if (dto.getStaticCardIds() == null) {
            deck.setStaticCardIds(existing.getStaticCardIds());
        }

        deckValidator.validate(deck);

        DeckEntity entity = genericMapper.map(deck, DeckEntity.class);
        DeckEntity saved = deckRepository.save(entity);
        return genericMapper.map(saved, DeckDTO.class);
    }

    @Transactional
    public boolean deleteDeck(String id) {
        if (!deckRepository.existsById(id)) {
            return false;
        }
        deckRepository.deleteById(id);
        return true;
    }
}
