package ar.edu.utn.frc.tup.piii.repositories.jpa;

import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GameJpaRepository extends JpaRepository<GameStateEntity, String> {
    List<GameStateEntity> findByPhase(GamePhase phase);
    List<GameStateEntity> findByPhaseIn(List<GamePhase> phases);
    boolean existsByPlayer1IdAndPhase(String player1Id, GamePhase phase);
    boolean existsByPlayer1IdAndPhaseIn(String player1Id, List<GamePhase> phases);
    boolean existsByPlayer2IdAndPhaseIn(String player2Id, List<GamePhase> phases);
}
