package ar.edu.utn.frc.tup.piii.domains.entities;

import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * SPEC-GAME-001 through SPEC-GAME-008
 * AGENTS.md - GameState Class
 * Root container of active game session
 * Attributes: gameId, phase, turnPhase, turnPlayerId, turnExpiresAt
 * Composition: [GameState] *--(1 to 2)--> [PlayerState]
 * Stored in PostgreSQL JSONB column with in-memory representation
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "game_states")
public class GameStateEntity {

    @Id
    @Column(name = "game_id")
    private String gameId;

    @Column (name = "phase")
    @Enumerated(EnumType.STRING)
    private GamePhase phase;

    @Column (name = "turn_phase")
    @Enumerated(EnumType.STRING)
    private TurnPhase turnPhase;

    @Column (name = "turn_player_id")
    private String turnPlayerId;

    @Column(name = "turn_expires_at")
    private Instant turnExpiresAt;

    @Column(name = "player1")
    private String player1Id;

    @Column(name = "player2")
    private String player2Id;

    @Column(name = "player1_deck_id")
    private String player1DeckId;

    @Column(name = "player2_deck_id")
    private String player2DeckId;

    @Column(name = "match_code", unique = true, length = 6)
    private String matchCode;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "active_stadium_id")
    private ActiveCardEntity activeStadium;
}
