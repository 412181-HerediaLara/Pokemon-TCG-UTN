package ar.edu.utn.frc.tup.piii.domains.model;

import ar.edu.utn.frc.tup.piii.domains.enums.VictoryType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MatchResult {

    private Long id;
    private String gameId;
    private String winnerId;
    private String loserId;
    private VictoryType victoryType;
    private int winnerEloBefore;
    private int loserEloBefore;
    private int eloChange;
    private Instant playedAt;
    private long durationSeconds;
}
