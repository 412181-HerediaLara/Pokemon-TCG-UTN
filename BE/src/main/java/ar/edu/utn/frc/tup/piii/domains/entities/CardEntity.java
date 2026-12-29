package ar.edu.utn.frc.tup.piii.domains.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * AGENTS.md - Card Abstract Class (JPA Entity)
 * Immutable template from external pokemontcg.io API
 * Cached in Caffeine Cache (12h TTL)
 * Single-table inheritance with supertype discriminator
 */

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "cards")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "supertype", discriminatorType = DiscriminatorType.STRING)
public abstract class CardEntity {

    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    private String rarity;
}
