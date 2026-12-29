package ar.edu.utn.frc.tup.piii.dtos.common;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.util.List;

import lombok.Builder;
import lombok.Data;

/**
 * SPEC-DECK-001, SPEC-DECK-002, SPEC-DECK-003, SPEC-DECK-004
 * Data Transfer Object for Deck
 * Contains: id, name, userId, staticCardIds
 * Used for API responses and requests
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeckDTO {
    /**
     * Identificador único del mazo (UUID)
     */
    private String id;
    /**
     * Nombre del mazo
     */
    private String name;
    /**
     * Identificador del usuario propietario
     */
    private String userId;
    private List<String> staticCardIds;
}
