package ar.edu.utn.frc.tup.piii.repositories.jpa;

import ar.edu.utn.frc.tup.piii.domains.entities.DeckEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * SPEC-DECK-001, SPEC-DECK-002, SPEC-DECK-003, SPEC-DECK-004
 * JPA Repository for Deck entity
 * Methods: findById(), findByUserId(), save(), delete()
 */
@Repository
public interface DeckRepository extends JpaRepository<DeckEntity, String> {

    List<DeckEntity> findByUserId(String userId);
}
