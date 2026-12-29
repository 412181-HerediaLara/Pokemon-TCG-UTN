package ar.edu.utn.frc.tup.piii.domains.entities;

import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
@Entity
@Table(name = "game_logs")
@Getter
@AllArgsConstructor
@NoArgsConstructor

public class GameLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_id")
    private String gameId;

    @Column(name = "player_id")
    private String playerId;

    @Column(name = "opponent_id")
    private String opponentId;

    @Column(name = "action_type")
    private String actionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "phase")
    private TurnPhase phase;

    @Column(name = "description")
    private String description;

    @Column(name = "timestamp")
    private Instant timestamp;

    @Column(name = "turn_number")
    private int turnNumber;
}
