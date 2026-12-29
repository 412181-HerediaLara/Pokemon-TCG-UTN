package ar.edu.utn.frc.tup.piii.repositories.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import ar.edu.utn.frc.tup.piii.domains.entities.MatchResultEntity;

@Repository
public interface MatchResultRepository extends JpaRepository<MatchResultEntity, Long> {

    MatchResultEntity findByGameId(String gameId);

    List<MatchResultEntity> findByWinnerId(String winnerId);

    List<MatchResultEntity> findByLoserId(String loserId);
}
