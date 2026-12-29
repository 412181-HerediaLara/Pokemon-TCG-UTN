package ar.edu.utn.frc.tup.piii.repositories.jpa;

import ar.edu.utn.frc.tup.piii.domains.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.EnergyType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
@Repository
public interface EnergyCardRepository extends JpaRepository<EnergyCardEntity, String> {
    List<EnergyCardEntity> findByEnergyType(EnergyType energyType);}
