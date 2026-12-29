package ar.edu.utn.frc.tup.piii.controllers.card;

import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.SaveCardResponse;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cards")
@AllArgsConstructor
public class CardController {
    private final CardService cardService;

    @GetMapping("/paginated")
    public ResponseEntity<?> getAllCards(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        if (page != null && size != null) {
            Pageable pageable = PageRequest.of(page, size);
            Page<CardDTO> result = cardService.getCardPaginated(pageable);
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.ok(cardService.getAll());
    }

    @GetMapping()
    public ResponseEntity<List<CardDTO>> getAll() {
        List<CardDTO> cards = cardService.getAll();
        if (!cards.isEmpty()) {
            return ResponseEntity.ok(cards);
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<CardDTO> getCard(@PathVariable String id) {
        return cardService.getCardById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/type/{superType}")
    public ResponseEntity<Page<CardDTO>> getCardsBySuperType(
            @PathVariable String superType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(cardService.getCardBySuperType(superType, PageRequest.of(page, size)));
    }

    @GetMapping("/search")
    public ResponseEntity<List<CardDTO>> searchCards(
            @RequestParam(required = false) String pokemonType,
            @RequestParam(required = false) String effectType,
            @RequestParam(required = false) String rarity,
            @RequestParam(required = false) String name) {
        List<CardDTO> cards = cardService.searchCards(pokemonType, effectType, rarity, name);
        if (!cards.isEmpty()) {
            return ResponseEntity.ok(cards);
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping()
    public ResponseEntity<SaveCardResponse> createCard(@RequestBody CardDTO cardDTO) {
        boolean saved = cardService.saveCard(cardDTO);
        if (saved) {
            return ResponseEntity.ok(new SaveCardResponse(true, "Card saved successfully", cardDTO.getId()));
        }
        return ResponseEntity.badRequest().body(new SaveCardResponse(false, "Failed to save card", cardDTO.getId()));
    }
}