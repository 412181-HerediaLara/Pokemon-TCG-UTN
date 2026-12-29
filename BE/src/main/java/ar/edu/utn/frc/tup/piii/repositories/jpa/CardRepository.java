package ar.edu.utn.frc.tup.piii.repositories.jpa;

import ar.edu.utn.frc.tup.piii.domains.entities.CardEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * SPEC-PERSISTENCE-001
 * JPA Repository for Card entity hierarchy
 * Methods: findById(), findAll(), save()
 */
@Repository
public interface CardRepository extends JpaRepository<CardEntity, String>, JpaSpecificationExecutor<CardEntity> {
    @Query(value = "SELECT * FROM cards WHERE supertype = :supertype", nativeQuery = true)
    Page<CardEntity> findBySupertype(@Param("supertype") String supertype, Pageable pageable);
}
