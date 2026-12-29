package ar.edu.utn.frc.tup.piii.controllers.deck;

import ar.edu.utn.frc.tup.piii.dtos.common.DeckDTO;
import ar.edu.utn.frc.tup.piii.services.deck.DeckService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * SPEC-DECK-001, SPEC-DECK-002, SPEC-DECK-003, SPEC-DECK-004
 * REST Controller for deck management endpoints
 * Endpoints: POST /api/decks, GET /api/decks, GET /api/decks/{id}, PUT /api/decks/{id}, DELETE /api/decks/{id}
 */
@RestController
@RequestMapping("/api/decks")
public class DeckController {

    private final DeckService deckService;

    public DeckController(DeckService deckService) {
        this.deckService = deckService;
    }

    @PostMapping
    public ResponseEntity<DeckDTO> createDeck(@RequestBody DeckDTO dto) {
        DeckDTO created = deckService.createDeck(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<DeckDTO>> getDecks(@RequestParam(value = "userId", required = false) String userId) {
        if (userId != null) {
            return ResponseEntity.ok(deckService.getDecksByUserId(userId));
        }
        return ResponseEntity.ok(List.of());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DeckDTO> getDeckById(@PathVariable String id) {
        DeckDTO dto = deckService.getDeckById(id);
        if (dto == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(dto);
    }

    @PutMapping("/{id}")
    public ResponseEntity<DeckDTO> updateDeck(@PathVariable String id, @RequestBody DeckDTO dto) {
        DeckDTO updated = deckService.updateDeck(id, dto);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDeck(@PathVariable String id) {
        boolean deleted = deckService.deleteDeck(id);
        if (!deleted) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
