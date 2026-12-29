package ar.edu.utn.frc.tup.piii.domains.entities;

import ar.edu.utn.frc.tup.piii.domains.enums.VictoryType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "match_results")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class MatchResultEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_id")
    private String gameId;

    @Column(name = "winner_id")
    private String winnerId;

    @Column(name = "loser_id")
    private String loserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "victory_type")
    private VictoryType victoryType;

    @Column(name = "winner_elo_before")
    private int winnerEloBefore;

    @Column(name = "loser_elo_before")
    private int loserEloBefore;

    @Column(name = "elo_change")
    private int eloChange;

    @Column(name = "played_at")
    private Instant playedAt;

    @Column(name = "duration_seconds")
    private long durationSeconds;
}
