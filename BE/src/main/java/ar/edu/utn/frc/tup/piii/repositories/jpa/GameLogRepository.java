package ar.edu.utn.frc.tup.piii.repositories.jpa;

import ar.edu.utn.frc.tup.piii.domains.entities.GameLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface GameLogRepository extends JpaRepository<GameLogEntity, Long> {

    List<GameLogEntity> findByGameId(String gameId);

    List<GameLogEntity> findByPlayerId(String playerId);
}