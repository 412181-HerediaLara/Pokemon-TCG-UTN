package ar.edu.utn.frc.tup.piii.repositories.jpa;

import ar.edu.utn.frc.tup.piii.domains.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.TrainerEffectType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
@Repository
public interface TrainerCardRepository extends JpaRepository<TrainerCardEntity, String> {
    List<TrainerCardEntity> findByEffectType(TrainerEffectType effectType);
}
