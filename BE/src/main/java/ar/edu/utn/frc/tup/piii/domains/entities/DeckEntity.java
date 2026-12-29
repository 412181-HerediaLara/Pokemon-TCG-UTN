package ar.edu.utn.frc.tup.piii.domains.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "decks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DeckEntity {

    @Id
    @Column(name = "id", nullable = false, length = 36)
    private String id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "deck_cards", joinColumns = @JoinColumn(name = "deck_id"))
    @Column(name = "card_id", nullable = false, length = 36)
    @OrderColumn(name = "card_order")
    private List<String> staticCardIds;

    public DeckEntity(String name, String userId, List<String> staticCardIds) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.userId = userId;
        this.staticCardIds = staticCardIds;
    }
}
