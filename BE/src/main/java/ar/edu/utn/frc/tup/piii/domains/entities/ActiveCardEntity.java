package ar.edu.utn.frc.tup.piii.domains.entities;

import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.domains.enums.CardZone;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * SPEC-GAME-005, SPEC-GAME-006, SPEC-GAME-008
 * AGENTS.md - ActiveCard Class
 * Mutable wrapper of physical card instance on board
 * Tracks dynamic counters: instanceId, staticCardId, damageCounters, attachedEnergyCount, statusConditions
 * ID Relation: [ActiveCard] --(1 to 1)--> [Card] via staticCardId
 * Composed by PlayerState in three spatial zones: hand, bench, activePokemon
 */
@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "active_card")
public class ActiveCardEntity {
    @Id
    @Column(name= "instance_id")
    private String instanceId;

    @Column(name = "static_card_id")
    private String staticCardId;

    @Column(name= "damage_counters")
    private int damageCounters;

    @Column(name= "attached_energy_count")
    private int attachedEnergyCount;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "active_card_status", joinColumns = @JoinColumn(name = "instance_id"))
    @Column(name = "status_conditions")
    private List<CardState> statusConditions;

    @Enumerated(EnumType.STRING)
    @Column(name = "zone")
    private CardZone zone;

    @ElementCollection
    @CollectionTable(name = "active_card_evolution_chain", joinColumns = @JoinColumn(name = "instance_id"))
    @OrderColumn(name = "chain_order")
    @Column(name = "card_id")
    private List<String> evolutionChainCardIds = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "active_card_attached_energy_types", joinColumns = @JoinColumn(name = "instance_id"))
    @Column(name = "energy_type")
    private List<String> attachedEnergyTypes = new ArrayList<>();

    @Column(name = "attached_tool_id", nullable = true)
    private String attachedToolId;
}
