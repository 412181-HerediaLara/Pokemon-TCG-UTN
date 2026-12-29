package ar.edu.utn.frc.tup.piii.domains.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "player_state")
public class PlayerStateEntity {

    @Id
    @Column(name = "player_id")
    private String playerId;

    @Column(name = "user_id")
    private String userId;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "player_state_id")
    @SQLRestriction("zone = 'HAND'")
    private List<ActiveCardEntity> hand = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "player_state_id")
    @SQLRestriction("zone = 'BENCH'")
    private List<ActiveCardEntity> bench = new ArrayList<>();

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "active_pokemon_id")
    private ActiveCardEntity activePokemon;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "player_deck_cards", joinColumns = @JoinColumn(name = "player_id"))
    @OrderColumn(name = "card_order")
    @Column(name = "card_id")
    private List<String> deckCardIds = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "player_prize_cards", joinColumns = @JoinColumn(name = "player_id"))
    @Column(name = "card_id")
    private List<String> prizeCardIds = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "player_discard_pile", joinColumns = @JoinColumn(name = "player_id"))
    @OrderColumn(name = "card_order")
    @Column(name = "card_id")
    private List<String> discardPile = new ArrayList<>();

    /** Registra si el jugador ya unió una energía de su mano en este turno */
    @Column(name = "energy_attached_this_turn", nullable = false)
    private boolean energyAttachedThisTurn = false;

    /** Registra si el jugador ya jugó una carta Supporter en este turno */
    @Column(name = "supporter_played_this_turn", nullable = false)
    private boolean supporterPlayedThisTurn = false;
    /**
     * Registra si el jugador ya realizó un retiro (retreat) en este turno.
     * REGLA: solo se permite 1 retiro por turno (equivalente al límite de energía
     * y de Supporter). Se resetea en TurnService.executeBetweenTurns().
     */
    @Column(name = "retreat_used_this_turn", nullable = false)
    private boolean retreatUsedThisTurn = false;

    @Column(name = "first_turn_played", nullable = false)
    private boolean firstTurnPlayed = false;

    @Column(name = "has_placed_pokemon", nullable = false)
    private boolean hasPlacedPokemon = false;

    @Column(name = "stadium_played_this_turn", nullable = false)
    private boolean stadiumPlayedThisTurn = false;

    /** Set true for the first player only; cleared in executeDrawCard() after skipping the draw. */
    @Column(name = "must_skip_draw", nullable = false)
    private boolean mustSkipDraw = false;

    /** Extra cards received due to opponent mulligans; shown as notification on game start. */
    @Column(name = "mulligans_received", nullable = false)
    private int mulligansReceived = 0;
}
