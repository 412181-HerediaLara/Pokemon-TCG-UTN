package ar.edu.utn.frc.tup.piii.repositories.jpa;

import ar.edu.utn.frc.tup.piii.domains.entities.PokemonCardEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
@Repository
public interface PokemonCardRepository extends JpaRepository<PokemonCardEntity, String> {
    @Query("""
        SELECT p
        FROM PokemonCardEntity p
        JOIN p.types t
        WHERE t = :type
    """)
    List<PokemonCardEntity> findByType(@Param("type") String type);}
