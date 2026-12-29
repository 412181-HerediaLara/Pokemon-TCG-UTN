package ar.edu.utn.frc.tup.piii.dtos.common;

import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * SPEC-GAME-005, SPEC-GAME-006
 * Data Transfer Object for ActiveCard
 * Contains: instanceId, staticCardId, damageCounters, attachedEnergyCount, statusConditions
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActiveCardDTO {

    private String instanceId;
    private String staticCardId;
    private int damageCounters;
    private int attachedEnergyCount;
    private List<CardState> statusConditions;
    private String attachedToolId;
}
