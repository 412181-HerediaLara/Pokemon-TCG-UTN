package ar.edu.utn.frc.tup.piii.dtos.common;

import ar.edu.utn.frc.tup.piii.domains.enums.VictoryType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatchResultDTO {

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
