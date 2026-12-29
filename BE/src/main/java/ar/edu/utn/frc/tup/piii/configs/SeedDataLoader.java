package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.domains.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.DeckRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class SeedDataLoader {

    private static final Logger log = LoggerFactory.getLogger(SeedDataLoader.class);
    private static final int MAX_WAIT_RETRIES = 15;
    private static final long WAIT_INTERVAL_MS = 2000;

    private final DeckRepository deckRepository;
    private final CardRepository cardRepository;
    private final ObjectMapper objectMapper;

    public SeedDataLoader(DeckRepository deckRepository, CardRepository cardRepository) {
        this.deckRepository = deckRepository;
        this.cardRepository = cardRepository;
        this.objectMapper = new ObjectMapper();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        waitForCards();

        if (deckRepository.count() > 3) {
            return;
        }

        try (InputStream is = getClass().getResourceAsStream("/data-seed.json")) {
            if (is == null) {
                log.warn("data-seed.json not found, skipping seed deck");
                return;
            }

            Map<String, Object> data = objectMapper.readValue(is, new TypeReference<>() {});
            String name = (String) data.get("name");
            String userId = (String) data.get("userId");
            List<String> cardIds = objectMapper.convertValue(data.get("staticCardIds"),
                    new TypeReference<List<String>>() {});

            DeckEntity deck = new DeckEntity(name, userId, cardIds);
            deckRepository.save(deck);
            log.info("Seed deck '{}' created with {} cards for user {}", name, cardIds.size(), userId);

            String testUserId = "550e8400-e29b-41d4-a716-446655440003";
            if (!testUserId.equals(userId)) {
                DeckEntity testDeck = new DeckEntity("UsuarioTest Deck", testUserId, cardIds);
                deckRepository.save(testDeck);
                log.info("Seed deck '{}' created with {} cards for user {}", testDeck.getName(), cardIds.size(), testUserId);
            }
        } catch (Exception e) {
            log.error("Failed to load seed deck", e);
        }

        // Create a no-basics deck for gary_oak to test mulligan error handling
        createNoBasicsDeck("550e8400-e29b-41d4-a716-446655440002");
    }

    private void createNoBasicsDeck(String userId) {
        try {
            List<CardEntity> energyCards = cardRepository.findBySupertype("ENERGY", Pageable.ofSize(1)).getContent();
            if (energyCards.isEmpty()) {
                log.warn("No ENERGY cards in catalog — skipping no-basics deck for {}", userId);
                return;
            }
            String energyId = energyCards.get(0).getId();
            List<String> cardIds = new ArrayList<>();
            for (int i = 0; i < 60; i++) {
                cardIds.add(energyId);
            }
            DeckEntity deck = new DeckEntity("Sin Básicos (Test Mulligan)", userId, cardIds);
            deckRepository.save(deck);
            log.info("No-basics deck created ({} × 60) for user {}", energyId, userId);
        } catch (Exception e) {
            log.warn("Could not create no-basics deck: {}", e.getMessage());
        }
    }

    private void waitForCards() {
        for (int i = 0; i < MAX_WAIT_RETRIES; i++) {
            if (cardRepository.count() > 0) {
                log.info("Card catalog ready ({} cards), proceeding with seed data", cardRepository.count());
                return;
            }
            log.info("Waiting for card sync (attempt {}/{})...", i + 1, MAX_WAIT_RETRIES);
            try {
                Thread.sleep(WAIT_INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("Interrupted while waiting for card sync, skipping seed deck");
                return;
            }
        }
        log.warn("Card catalog not ready after {} attempts, creating seed deck anyway", MAX_WAIT_RETRIES);
    }
}
