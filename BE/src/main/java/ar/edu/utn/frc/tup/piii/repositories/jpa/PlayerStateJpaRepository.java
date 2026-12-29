package ar.edu.utn.frc.tup.piii.repositories.jpa;

import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PlayerStateJpaRepository extends JpaRepository<PlayerStateEntity, String> {
    Optional<PlayerStateEntity> findByUserId(String userId);
}
